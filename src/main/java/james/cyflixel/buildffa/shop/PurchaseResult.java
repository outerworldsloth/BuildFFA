package james.cyflixel.buildffa.shop;

/** Outcome of spending coins on a kit, cosmetic or shop item. */
public enum PurchaseResult {
    SUCCESS,
    ALREADY_OWNED,
    NOT_ENOUGH_COINS,
    NOT_PURCHASABLE,
    INVENTORY_FULL
}
