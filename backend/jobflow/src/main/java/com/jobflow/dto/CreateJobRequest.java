package com.jobflow.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateJobRequest {
  @NotBlank
  private String type;

  private boolean simulateFailure = false;

  // Optional: client can supply idempotency key; if empty, server generates one.
  private String idempotencyKey;

  public String getType() { return type; }
  public void setType(String type) { this.type = type; }

  public boolean isSimulateFailure() { return simulateFailure; }
  public void setSimulateFailure(boolean simulateFailure) { this.simulateFailure = simulateFailure; }

  public String getIdempotencyKey() { return idempotencyKey; }
  public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
