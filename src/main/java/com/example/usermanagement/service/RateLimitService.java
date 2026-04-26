package com.example.usermanagement.service;

import com.example.usermanagement.annotation.RateLimit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitService.class);

    private final Map<String, List<Long>> requestCache = new ConcurrentHashMap<>();

    public synchronized boolean tryAcquire(String key, int limitCount, int timeWindow) {
        long currentTime = System.currentTimeMillis();
        long windowStartTime = currentTime - timeWindow * 1000L;

        List<Long> timestamps = requestCache.computeIfAbsent(key, k -> new ArrayList<>());

        timestamps.removeIf(time -> time < windowStartTime);

        if (timestamps.size() >= limitCount) {
            logger.warn("【限流触发】Key: {}, 限制: {}次/{}秒, 当前请求数: {}",
                    key, limitCount, timeWindow, timestamps.size());
            return false;
        }

        timestamps.add(currentTime);
        logger.debug("【限流检查】Key: {}, 当前请求数: {}/{}", key, timestamps.size(), limitCount);
        return true;
    }

    public String generateKey(RateLimit.LimitType type, String ip, Long userId, String requestUri) {
        switch (type) {
            case IP:
                return "rate_limit:ip:" + ip;
            case USER:
                if (userId != null) {
                    return "rate_limit:user:" + userId;
                }
                return "rate_limit:ip:" + ip;
            default:
                return "rate_limit:uri:" + requestUri;
        }
    }

    public void clearCache() {
        requestCache.clear();
        logger.info("【限流】缓存已清空");
    }
}