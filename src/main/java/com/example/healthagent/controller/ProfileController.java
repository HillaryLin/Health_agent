package com.example.healthagent.controller;

import com.example.healthagent.common.result.Result;
import com.example.healthagent.dto.profile.ProfileSaveRequest;
import com.example.healthagent.dto.profile.ProfileUpdateRequest;
import com.example.healthagent.service.ProfileService;
import com.example.healthagent.vo.profile.ProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@Tag(name = "健康档案")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    @Operation(summary = "查询健康档案")
    public Result<ProfileVO> getProfile(@RequestParam @NotNull(message = "userId cannot be null") Long userId) {
        return Result.success(profileService.getProfile(userId));
    }

    @PostMapping
    @Operation(summary = "创建健康档案")
    public Result<ProfileVO> saveProfile(@Valid @RequestBody ProfileSaveRequest request) {
        return Result.success(profileService.saveProfile(request));
    }

    @PutMapping
    @Operation(summary = "更新健康档案")
    public Result<ProfileVO> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return Result.success(profileService.updateProfile(request));
    }
}
