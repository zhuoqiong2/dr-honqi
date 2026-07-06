package com.dr.honqi.service.repository;

public interface FaceEncodingStore {
    void addEncoding(String userId, double[] encoding);
    java.util.Map<String, double[]> getUserCentroids();
    boolean hasAny();
}
