package com.eazybytes.mcpserverstdio.model;

// This information will be received from mcp client
public record TicketRequest(String issue, String username) {
}