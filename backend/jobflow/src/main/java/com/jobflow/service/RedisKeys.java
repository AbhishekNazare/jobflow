package com.jobflow.service;

public class RedisKeys {
  public static String progressKey(String jobId) { return "job:" + jobId + ":progress"; }
  public static String statusKey(String jobId) { return "job:" + jobId + ":status"; }
  public static String cancelKey(String jobId) { return "job:" + jobId + ":cancel"; }
}
