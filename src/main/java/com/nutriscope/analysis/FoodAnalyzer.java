package com.nutriscope.analysis;

public interface FoodAnalyzer {

    /** Identifies the foods in a description and/or photo and estimates their nutrients. */
    AnalysisDraft analyze(String description, ImageInput image);

    /** Short name of the analyser, stored on each meal ("AI" or "DATABASE"). */
    String source();
}
