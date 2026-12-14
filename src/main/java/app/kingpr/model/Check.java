package app.kingpr.model;

/** A CI check run against a pull request. */
public record Check(String name, CheckStatus status) {
}
