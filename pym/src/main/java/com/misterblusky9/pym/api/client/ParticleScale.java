package com.misterblusky9.pym.api.client;

import com.misterblusky9.pym.internal.client.ParticleEmitterSource;

public final class ParticleScale {
    public static Scope emitAt(double scale) {
        return new Scope(ParticleEmitterSource.push(scale));
    }

    public static final class Scope implements AutoCloseable {
        private final ParticleEmitterSource.Scope inner;

        private Scope(ParticleEmitterSource.Scope inner) {
            this.inner = inner;
        }

        @Override
        public void close() {
            inner.close();
        }
    }

    private ParticleScale() {}
}
