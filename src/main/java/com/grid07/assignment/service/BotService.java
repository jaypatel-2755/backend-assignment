package com.grid07.assignment.service;

import com.grid07.assignment.entity.Bot;
import com.grid07.assignment.exception.ResourceNotFoundException;
import com.grid07.assignment.repository.BotRepository;
import org.springframework.stereotype.Service;

@Service
public class BotService {

    private final BotRepository botRepository;

    public BotService(BotRepository botRepository) {
        this.botRepository = botRepository;
    }

    public Bot getBot(Long id) {
        return botRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bot %d not found".formatted(id)));
    }
}
