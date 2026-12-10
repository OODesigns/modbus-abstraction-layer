package com.oodesigns.devicecomms.testkit;

import com.oodesigns.devicecomms.domain.Response;
import com.oodesigns.devicecomms.domain.communication.CommunicationClient;
import com.oodesigns.devicecomms.domain.communication.PointAddress;
import com.oodesigns.devicecomms.domain.communication.PointSnapshot;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Test-only client whose reads fail with a supplied exception, either thrown directly or as a failed future.
 */
public final class FailingCommunicationClient implements CommunicationClient {
    private final RuntimeException readFault;
    private final boolean throwSynchronously;

    private FailingCommunicationClient(final RuntimeException readFault, final boolean throwSynchronously) {
        this.readFault = Objects.requireNonNull(readFault, "readFault");
        this.throwSynchronously = throwSynchronously;
    }

    public static FailingCommunicationClient throwingOnRead(final RuntimeException readFault) {
        return new FailingCommunicationClient(readFault, true);
    }

    public static FailingCommunicationClient failingFutureOnRead(final RuntimeException readFault) {
        return new FailingCommunicationClient(readFault, false);
    }

    @Override
    public CompletableFuture<Response<Void>> connect() {
        return CompletableFuture.completedFuture(Response.success());
    }

    @Override
    public CompletableFuture<Response<Void>> disconnect() {
        return CompletableFuture.completedFuture(Response.success());
    }

    @Override
    public Response<Boolean> isConnected() {
        return Response.success(true);
    }

    @Override
    public CompletableFuture<Response<PointSnapshot>> read(final List<PointAddress<?>> points) {
        if (throwSynchronously) {
            throw readFault;
        }
        return CompletableFuture.failedFuture(readFault);
    }

    @Override
    public <T> CompletableFuture<Response<Void>> write(final PointAddress<T> point, final T value) {
        return CompletableFuture.completedFuture(Response.failure("failing test client is read-only"));
    }
}
