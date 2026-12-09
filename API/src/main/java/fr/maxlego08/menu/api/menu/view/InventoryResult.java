package fr.maxlego08.menu.api.menu.view;

/**
 * What came of preparing a view before it is shown, returned by
 * {@link fr.maxlego08.menu.api.menu.type.ContainerMenu#openInventory}.
 */
public enum InventoryResult {

	/**
	 * The menu may open; it is shown at once.
	 */
	SUCCESS,
	/**
	 * The menu is built off the main thread and shown a little later.
	 */
	SUCCESS_ASYNC,
	/**
	 * The menu cannot be opened, for example because it is not of the expected kind.
	 */
	ERROR,
	/**
	 * The opening is stopped and the inventory closed.
	 */
	CLOSE,
	/**
	 * The open requirement of the menu refused the player.
	 */
	PERMISSION,

}
