package com.example.usermanagement.context;

public class UserContext {

    private static final ThreadLocal<CurrentUser> CURRENT_USER = new ThreadLocal<>();

    public static void setCurrentUser(CurrentUser user) {
        CURRENT_USER.set(user);
    }

    public static CurrentUser getCurrentUser() {
        return CURRENT_USER.get();
    }

    public static void clear() {
        CURRENT_USER.remove();
    }

    public static class CurrentUser {
        private Long userId;
        private String username;
        private String permissions;

        public CurrentUser() {
        }

        public CurrentUser(Long userId, String username, String permissions) {
            this.userId = userId;
            this.username = username;
            this.permissions = permissions;
        }

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPermissions() {
            return permissions;
        }

        public void setPermissions(String permissions) {
            this.permissions = permissions;
        }
    }
}