package com.eazybytes.mcpserverstdio.tool;

import com.eazybytes.mcpserverstdio.entity.HelpDeskTicket;
import com.eazybytes.mcpserverstdio.model.TicketRequest;
import com.eazybytes.mcpserverstdio.service.HelpDeskTicketService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import java.util.List;

// These tools will be exposed by mcp server to mcp client LLM model
@Component
@RequiredArgsConstructor
public class HelpDeskTools {
    private static final Logger LOGGER = LoggerFactory.getLogger(HelpDeskTools.class);

    private final HelpDeskTicketService service;

    // We should use McpTool/McpToolParam annotations when we want to expose tool from an external project
    @McpTool(name = "createTicket", description = "Create the Support Ticket")
    public String createTicket(@McpToolParam(description = "Details to create a Support ticket") TicketRequest ticketRequest) {
        LOGGER.info("Creating support ticket for user: {} with details: {}", ticketRequest.username(), ticketRequest);
        HelpDeskTicket savedTicket = service.createTicket(ticketRequest);
        LOGGER.info("Ticket created successfully. Ticket ID: {}, Username: {}", savedTicket.getId(), savedTicket.getUsername());
        return "Ticket #" + savedTicket.getId() + " created successfully for user " + savedTicket.getUsername();
    }

    // We should use McpTool/McpToolParam annotations when we want to expose tool from an external project
    @McpTool(name="getTicketStatus", description = "Fetch the status of the tickets based on a given username")
    public List<HelpDeskTicket> getTicketStatus(@McpToolParam(description = "Username to fetch the status of the help desk tickets") String username) {
        LOGGER.info("Fetching tickets for user: {}", username);
        List<HelpDeskTicket> tickets = service.getTicketsByUsername(username);
        LOGGER.info("Found {} tickets for user: {}", tickets.size(), username);
        return tickets;
    }
}
