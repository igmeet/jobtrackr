package com.jobtrackr.dto;

public record ChangePasswordRequest(String oldPassword, String newPassword) {}
