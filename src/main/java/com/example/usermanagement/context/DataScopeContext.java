package com.example.usermanagement.context;

public class DataScopeContext {

    private static final ThreadLocal<DataScopeInfo> DATA_SCOPE_INFO = new ThreadLocal<>();

    public static void setDataScopeInfo(DataScopeInfo info) {
        DATA_SCOPE_INFO.set(info);
    }

    public static DataScopeInfo getDataScopeInfo() {
        return DATA_SCOPE_INFO.get();
    }

    public static void clear() {
        DATA_SCOPE_INFO.remove();
    }

    public static class DataScopeInfo {
        private Long deptId;
        private Long userId;
        private String scopeType;
        private boolean enabled;

        public DataScopeInfo() {
            this.enabled = false;
        }

        public DataScopeInfo(Long deptId, Long userId, String scopeType) {
            this.deptId = deptId;
            this.userId = userId;
            this.scopeType = scopeType;
            this.enabled = true;
        }

        public Long getDeptId() {
            return deptId;
        }

        public void setDeptId(Long deptId) {
            this.deptId = deptId;
        }

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getScopeType() {
            return scopeType;
        }

        public void setScopeType(String scopeType) {
            this.scopeType = scopeType;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}