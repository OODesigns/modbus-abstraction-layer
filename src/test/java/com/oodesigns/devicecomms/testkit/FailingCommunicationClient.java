package com.oodesigns.devicecomms.testkit;

import com.oodesigns.devicecomms.domain.Response;
import com.oodesigns.devicecomms.domain.communication.CommunicationClient;
import com.oodesigns.devicecomms.domain.communication.PointAddress;
import com.oodesigns.devicecomms.domain.communication.PointSnapshot;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Test-only client whose reads fail: by throwing, by a failed future, or by returning no future or no result.
 */
public final class FailingCommunicationClient implements CommunicationClient {
    private final Supplier<CompletableFuture<Response<PointSnapshot>>> readBehaviour;

    private FailingCommunicationClient(final Supplier<CompletableFuture<Response<PointSnapshot>>> readBehaviour) {
        this.readBehaviour = Objects.requireNonNull(readBehaviour, "readBehaviour");
    }

    public static FailingCommunicationClient throwingOnRead(final RuntimeException readFault) {
        Objects.requireNonNull(readFault, "readFault");
        return new FailingCommunicationClient(() -> {
            throw readFault;
        });
    }

    public static FailingCommunicationClient failingFutureOnRead(final RuntimeException readFault) {
        Objects.requireNonNull(readFault, "readFault");
        return new FailingCommunicationClient(() -> CompletableFuture.failedFuture(readFault));
    }

    public static FailingCommunicationClient returningNullFutureOnRead() {
        return new FailingCommunicationClient(() -> null);
    }

    public static FailingCommunicationClient completingWithNullOnRead() {
        return new FailingCommunicationClient(() -> CompletableFuture.completedFuture(null));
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
        return readBehaviour.get();
    }

    @Override
    public <T> CompletableFuture<Response<Void>> write(final PointAddress<T> point, final T value) {
        return CompletableFuture.completedFuture(Response.failure("failing test client is read-only"));
    }
}
