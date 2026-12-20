package me.autobot.playerdoll.api.inv.button;

public class ActionButton extends InvButton {

    private final String name;

    public ActionButton(String name) {
        this.name = name;
        put(this);
    }

    @Override
    public boolean isToggleable() {
        return false;
    }

    @Override
    public String registerName() {
        return name;
    }


    // Common Buttons
    public static final ActionButton NONE = new ActionButton("NONE");
    public static final ActionButton RETURN = new ActionButton("RETURN");
    public static final ActionButton PREVIOUS_PAGE = new ActionButton("PREVIOUS_PAGE");
    public static final ActionButton NEXT_PAGE = new ActionButton("NEXT_PAGE");
    public static final ActionButton PAGE_DISPLAY = new ActionButton("PAGE_DISPLAY");

    // INFO menu
    public static final ActionButton OPEN_DOLL_SETTING = new ActionButton("OPEN_DOLL_SETTING");
    public static final ActionButton OPEN_GSETTING = new ActionButton("OPEN_GSETTING");
    public static final ActionButton OPEN_DATA = new ActionButton("OPEN_DATA");
    public static final ActionButton OPEN_SKIN_MENU = new ActionButton("OPEN_SKIN_MENU");
    public static final ActionButton DOLL_OFFLINE = new ActionButton("DOLL_OFFLINE");
    public static final ActionButton DOLL_REMOVE = new ActionButton("DOLL_REMOVE");

    // SKIN menu
    public static final ActionButton APPLY_SKIN = new ActionButton("APPLY_SKIN");
    public static final ActionButton SKIN_TAB_SR_RECOMMENDATIONS = new ActionButton("SKIN_TAB_SR_RECOMMENDATIONS");
    public static final ActionButton SKIN_TAB_SR = new ActionButton("SKIN_TAB_SR");
    public static final ActionButton SKIN_TAB_CATALOG = new ActionButton("SKIN_TAB_CATALOG");
    public static final ActionButton SKIN_TAB_ONLINE = new ActionButton("SKIN_TAB_ONLINE");
    public static final ActionButton SKIN_USE_SELF = new ActionButton("SKIN_USE_SELF");
    public static final ActionButton SKIN_INPUT_PROMPT = new ActionButton("SKIN_INPUT_PROMPT");
    public static final ActionButton SKIN_RESET = new ActionButton("SKIN_RESET");

    // DATA menu
    public static final ActionButton OPEN_BACKPACK = new ActionButton("OPEN_BACKPACK");
    public static final ActionButton OPEN_INVENTORY = new ActionButton("OPEN_INVENTORY");
    public static final ActionButton OPEN_ENDER_CHEST = new ActionButton("OPEN_ENDER_CHEST");
    public static final ActionButton GET_EXP = new ActionButton("GET_EXP");

}
