package com.thales.genai.dto;

public class AccountInfo {
    private String state;
    private String favoriteProduct;
    private String accountId;
    private String comments;

    public AccountInfo() {
    }

    public AccountInfo(String state, String favoriteProduct,String accountId) {
        this.state = state;
        this.favoriteProduct = favoriteProduct;
        this.accountId = accountId;
    }
    
    public String getComments() {
        return comments;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }
    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }


    public String getFavoriteProduct() {
        return favoriteProduct;
    }

    public void setFavoriteProduct(String favoriteProduct) {
        this.favoriteProduct = favoriteProduct;
    }

    @Override
    public String toString() {
        return "AccountInfo{" +
        		"accountId='" + accountId + '\'' +
                "state='" + state + '\'' +
                ", favoriteProduct='" + favoriteProduct + '\'' +
                '}';
    }
}
