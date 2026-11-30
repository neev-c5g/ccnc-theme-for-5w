package dev.neev.ccnc_media; public final class ArtworkPipeline<T> { public interface Sink<T> { void onArtwork(T t); } }
