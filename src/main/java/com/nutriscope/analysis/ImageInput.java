package com.nutriscope.analysis;

/** A meal photo as raw bytes plus its MIME type (image/jpeg, image/png, image/gif or image/webp). */
public record ImageInput(byte[] bytes, String mediaType) {
}
