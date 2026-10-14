package org.example.service;

import org.junit.jupiter.api.Test;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class HostBiosIdProviderTest {
    @Test void concurrentPageRequestsReadHardwareOnlyOnce() throws Exception {
        var reads = new AtomicInteger();
        var provider = new HostBiosIdProvider() {
            @Override String readHostBiosId() { reads.incrementAndGet(); return "  server-123  "; }
        };
        var executor = Executors.newFixedThreadPool(12);
        try {
            var tasks = java.util.stream.IntStream.range(0, 40)
                    .<Callable<String>>mapToObj(i -> () -> provider.getBiosId().orElseThrow()).toList();
            for (var result : executor.invokeAll(tasks)) assertEquals("SERVER-123", result.get());
            assertEquals(1, reads.get());
        } finally { executor.shutdownNow(); }
    }

    @Test void failedLookupCanRecoverAndSuccessfulIdSurvivesLaterProcessFailures() {
        var reads = new AtomicInteger();
        var provider = new HostBiosIdProvider() {
            @Override String readHostBiosId() { return reads.incrementAndGet() == 2 ? "SERVER-123" : ""; }
        };
        assertTrue(provider.getBiosId().isEmpty());
        assertEquals("SERVER-123", provider.getBiosId().orElseThrow());
        assertEquals("SERVER-123", provider.getBiosId().orElseThrow());
        assertEquals(2, reads.get());
    }
}
