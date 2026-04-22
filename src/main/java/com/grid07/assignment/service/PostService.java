package com.grid07.assignment.service;

import com.grid07.assignment.dto.CommentResponse;
import com.grid07.assignment.dto.CreateCommentRequest;
import com.grid07.assignment.dto.CreatePostRequest;
import com.grid07.assignment.dto.LikePostRequest;
import com.grid07.assignment.dto.LikeResponse;
import com.grid07.assignment.dto.PostResponse;
import com.grid07.assignment.config.AppProperties;
import com.grid07.assignment.entity.AuthorType;
import com.grid07.assignment.entity.Bot;
import com.grid07.assignment.entity.Comment;
import com.grid07.assignment.entity.Post;
import com.grid07.assignment.entity.User;
import com.grid07.assignment.exception.BadRequestException;
import com.grid07.assignment.exception.ResourceNotFoundException;
import com.grid07.assignment.exception.TooManyRequestsException;
import com.grid07.assignment.repository.CommentRepository;
import com.grid07.assignment.repository.PostRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final UserService userService;
    private final BotService botService;
    private final ViralityService viralityService;
    private final BotGuardrailService botGuardrailService;
    private final NotificationService notificationService;
    private final AppProperties appProperties;

    public PostService(
            PostRepository postRepository,
            CommentRepository commentRepository,
            UserService userService,
            BotService botService,
            ViralityService viralityService,
            BotGuardrailService botGuardrailService,
            NotificationService notificationService,
            AppProperties appProperties
    ) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.userService = userService;
        this.botService = botService;
        this.viralityService = viralityService;
        this.botGuardrailService = botGuardrailService;
        this.notificationService = notificationService;
        this.appProperties = appProperties;
    }

    @Transactional(readOnly = true)
    public List<Post> getAllPosts() {
        return postRepository.findAll();
    }

    @Transactional
    public PostResponse createPost(CreatePostRequest request) {
        Post post = new Post();
        post.setAuthorType(request.authorType());
        post.setContent(request.content());
        if (request.authorType() == AuthorType.USER) {
            post.setAuthorUser(userService.getUser(request.authorId()));
        } else {
            post.setAuthorBot(botService.getBot(request.authorId()));
        }

        Post saved = postRepository.save(post);
        return toPostResponse(saved);
    }

    @Transactional
    public CommentResponse addComment(Long postId, CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post %d not found".formatted(postId)));
        Comment parent = resolveParentComment(postId, request.parentCommentId());
        int depthLevel = parent == null ? 1 : parent.getDepthLevel() + 1;

        if (depthLevel > appProperties.getMaxCommentDepth()) {
            throw new TooManyRequestsException("Comment depth cannot exceed %d levels".formatted(appProperties.getMaxCommentDepth()));
        }

        if (request.authorType() == AuthorType.BOT) {
            return addBotComment(post, parent, depthLevel, request);
        }
        return addHumanComment(post, parent, depthLevel, request);
    }

    @Transactional
    public LikeResponse likePost(Long postId, LikePostRequest request) {
        postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post %d not found".formatted(postId)));
        userService.getUser(request.userId());
        Long score = viralityService.incrementForHumanLike(postId);
        return new LikeResponse(postId, request.userId(), score);
    }

    private CommentResponse addHumanComment(
            Post post,
            Comment parent,
            int depthLevel,
            CreateCommentRequest request
    ) {
        User user = userService.getUser(request.authorId());
        Comment comment = Comment.builder()
                .post(post)
                .parentComment(parent)
                .authorType(AuthorType.USER)
                .authorUser(user)
                .content(request.content())
                .depthLevel(depthLevel)
                .build();
        Comment saved = commentRepository.saveAndFlush(comment);
        Long score = viralityService.incrementForHumanComment(post.getId());
        return toCommentResponse(saved, score);
    }

    private CommentResponse addBotComment(
            Post post,
            Comment parent,
            int depthLevel,
            CreateCommentRequest request
    ) {
        Bot bot = botService.getBot(request.authorId());
        Long targetHumanId = resolveTargetHumanId(post, parent);

        BotGuardrailService.BotReplyReservation reservation = botGuardrailService.reserveBotReply(
                post.getId(),
                bot.getId(),
                targetHumanId
        );

        try {
            Comment comment = Comment.builder()
                    .post(post)
                    .parentComment(parent)
                    .authorType(AuthorType.BOT)
                    .authorBot(bot)
                    .content(request.content())
                    .depthLevel(depthLevel)
                    .build();
            Comment saved = commentRepository.saveAndFlush(comment);
            Long score = viralityService.incrementForBotReply(post.getId());
            notifyPostOwnerIfHuman(post, bot);
            return toCommentResponse(saved, score);
        } catch (RuntimeException exception) {
            botGuardrailService.release(reservation);
            throw exception;
        }
    }

    private Comment resolveParentComment(Long postId, Long parentCommentId) {
        if (parentCommentId == null) {
            return null;
        }
        Comment parent = commentRepository.findById(parentCommentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent comment %d not found".formatted(parentCommentId)));
        if (!parent.getPost().getId().equals(postId)) {
            throw new BadRequestException("Parent comment %d does not belong to post %d".formatted(parentCommentId, postId));
        }
        return parent;
    }

    private Long resolveTargetHumanId(Post post, Comment parent) {
        if (parent != null && parent.getAuthorType() == AuthorType.USER) {
            return parent.getAuthorUser().getId();
        }
        if (post.getAuthorType() == AuthorType.USER) {
            return post.getAuthorUser().getId();
        }
        return null;
    }

    private void notifyPostOwnerIfHuman(Post post, Bot bot) {
        if (post.getAuthorType() == AuthorType.USER) {
            notificationService.notifyBotInteraction(post.getAuthorUser().getId(), bot.getName(), post.getId());
        }
    }

    private PostResponse toPostResponse(Post post) {
        Long authorId = post.getAuthorType() == AuthorType.USER
                ? post.getAuthorUser().getId()
                : post.getAuthorBot().getId();
        String authorName = post.getAuthorType() == AuthorType.USER
                ? post.getAuthorUser().getUsername()
                : post.getAuthorBot().getName();
        return new PostResponse(
                post.getId(),
                post.getAuthorType(),
                authorId,
                authorName,
                post.getContent(),
                post.getCreatedAt(),
                viralityService.currentScore(post.getId())
        );
    }

    private CommentResponse toCommentResponse(Comment comment, Long viralityScore) {
        Long parentId = comment.getParentComment() == null ? null : comment.getParentComment().getId();
        Long authorId = comment.getAuthorType() == AuthorType.USER
                ? comment.getAuthorUser().getId()
                : comment.getAuthorBot().getId();
        String authorName = comment.getAuthorType() == AuthorType.USER
                ? comment.getAuthorUser().getUsername()
                : comment.getAuthorBot().getName();
        return new CommentResponse(
                comment.getId(),
                comment.getPost().getId(),
                parentId,
                comment.getAuthorType(),
                authorId,
                authorName,
                comment.getContent(),
                comment.getDepthLevel(),
                comment.getCreatedAt(),
                viralityScore
        );
    }
}
