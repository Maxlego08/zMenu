package fr.maxlego08.menu.api.bedrock;

/**
 * Where the image of a Bedrock form button comes from.
 */
public enum BedrockImageType {
    /**
     * An image downloaded from a URL.
     */
    URL,
    /**
     * An image of the client's resource packs, by its path.
     */
    PATH,
    /**
     * No image.
     */
    NONE,
}
