package com.bakery.bot.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;


@Data
public class UserSession {

    private State state = State.MAIN_MENU;

    private Long   selectedBreadId;
    private String selectedBreadName;
    private List<CartItemDto> cart = new ArrayList<>();
    private int    editIndex = -1;

    private String pendingName;
    private String pendingDescription;
    private String pendingPrice;

    private Long   updatingBreadId;
    private String updatingBreadName;

    public void resetCart() {
        cart.clear();
        selectedBreadId   = null;
        selectedBreadName = null;
        editIndex         = -1;
    }

    public enum State {
        MAIN_MENU,
        SELECTING_BREAD,
        ENTERING_QUANTITY,
        VIEWING_CART,
        EDITING_QUANTITY,
        WAITING_PHONE,
        WAITING_LOCATION,

        ADMIN_MENU,
        ADMIN_ADD_NAME,
        ADMIN_ADD_DESC,
        ADMIN_ADD_PRICE,
        ADMIN_ADD_PHOTO,
        ADMIN_UPDATE_SELECT,
        ADMIN_UPDATE_PRICE,
        ADMIN_DELETE_SELECT,

        ADMIN_EDIT_CHOOSE_FIELD, ADMIN_EDIT_NAME, ADMIN_EDIT_PRICE, ADMIN_EDIT_PHOTO, ADMIN_EDIT_DESCRIPTION
    }
}
