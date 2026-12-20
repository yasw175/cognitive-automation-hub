package com.ibmprep.cpa.repository;

import com.ibmprep.cpa.model.ExecutionLog;
import com.ibmprep.cpa.model.Ticket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Thread-safe in-memory repository storing tickets and immutable workflow audit logs.
 */
public class TicketRepository {

    private final ConcurrentHashMap<String, Ticket> tickets = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<ExecutionLog> logs = new CopyOnWriteArrayList<>();

    public Ticket saveTicket(Ticket ticket) {
        tickets.put(ticket.id(), ticket);
        return ticket;
    }

    public Optional<Ticket> findById(String id) {
        return Optional.ofNullable(tickets.get(id));
    }

    public List<Ticket> findAllTickets() {
        return new ArrayList<>(tickets.values());
    }

    public void appendLog(ExecutionLog log) {
        logs.add(log);
    }

    public List<ExecutionLog> findAllLogs() {
        return Collections.unmodifiableList(logs);
    }
}
