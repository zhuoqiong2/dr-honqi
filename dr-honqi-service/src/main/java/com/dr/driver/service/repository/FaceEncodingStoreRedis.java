package com.dr.driver.service.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class FaceEncodingStoreRedis implements FaceEncodingStore {
    private final StringRedisTemplate redis;
    private static final String KEY_PREFIX = "face:enc:";

    @Override
    public void addEncoding(String userId, double[] encoding) {
        String key = KEY_PREFIX + userId;
        String value = toCsv(encoding);
        redis.opsForList().rightPush(key, value);
    }

    @Override
    public Map<String, double[]> getUserCentroids() {
        Set<String> keys = Objects.requireNonNull(redis.keys(KEY_PREFIX + "*"));
        Map<String, double[]> result = new HashMap<>();
        for (String key : keys) {
            List<String> list = redis.opsForList().range(key, 0, -1);
            if (list == null || list.isEmpty()) continue;
            double[] centroid = centroid(list);
            String userId = key.substring(KEY_PREFIX.length());
            result.put(userId, centroid);
        }
        return result;
    }

    @Override
    public boolean hasAny() {
        Set<String> keys = redis.keys(KEY_PREFIX + "*");
        return keys != null && !keys.isEmpty();
    }

    private String toCsv(double[] arr) {
        StringBuilder sb = new StringBuilder(arr.length * 6);
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(arr[i]);
        }
        return sb.toString();
    }

    private double[] parseCsv(String s) {
        String[] parts = s.split(",");
        double[] arr = new double[parts.length];
        for (int i = 0; i < parts.length; i++) {
            arr[i] = Double.parseDouble(parts[i]);
        }
        return arr;
    }

    private double[] centroid(List<String> encList) {
        int n = encList.size();
        double[] sum = null;
        for (String s : encList) {
            double[] v = parseCsv(s);
            if (sum == null) {
                sum = new double[v.length];
            }
            for (int i = 0; i < v.length; i++) {
                sum[i] += v[i];
            }
        }
        if (sum == null) return null;
        for (int i = 0; i < sum.length; i++) {
            sum[i] /= n;
        }
        return sum;
    }
}
