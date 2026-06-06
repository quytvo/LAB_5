package com.lab5.ex2;

final class LoaderResult {

    private final String contentPreview;
    private final String errorMessage;

    private LoaderResult(String contentPreview, String errorMessage) {
        this.contentPreview = contentPreview;
        this.errorMessage = errorMessage;
    }

    static LoaderResult success(String contentPreview) {
        return new LoaderResult(contentPreview, null);
    }

    static LoaderResult error(String errorMessage) {
        return new LoaderResult(null, errorMessage);
    }

    boolean hasError() {
        return errorMessage != null;
    }

    String getContentPreview() {
        return contentPreview;
    }

    String getErrorMessage() {
        return errorMessage;
    }
}
