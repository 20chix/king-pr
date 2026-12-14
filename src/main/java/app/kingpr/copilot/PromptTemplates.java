package app.kingpr.copilot;

/** Keeps the editable prompt template of each kind. */
public interface PromptTemplates {

  /** Returns the kind's current template. */
  PromptTemplate template(PromptKind kind);

  /** Saves an edited template for the kind. */
  void save(PromptKind kind, PromptTemplate template);

  /** Puts the kind's built-in template back. */
  default void reset(PromptKind kind) {
    save(kind, kind.defaultTemplate());
  }

  /** Returns where the kind's template is kept, for people to read. */
  String location(PromptKind kind);
}
