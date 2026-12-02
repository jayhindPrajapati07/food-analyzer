package com.nutriscope.analysis;

/** The analyser could not produce a result (unavailable, refused, or failed). */
public class AnalysisException extends RuntimeException {

    public AnalysisException(String message) {
        super(message);
    }

    public AnalysisException(String message, Throwable cause) {
        super(message, cause);
    }
}
