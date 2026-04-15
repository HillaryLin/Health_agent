package com.example.healthagent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.dto.profile.ProfileSaveRequest;
import com.example.healthagent.dto.profile.ProfileUpdateRequest;
import com.example.healthagent.entity.UserHealthProfile;
import com.example.healthagent.mapper.UserHealthProfileMapper;
import com.example.healthagent.service.ProfileService;
import com.example.healthagent.vo.profile.ProfileVO;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final UserHealthProfileMapper userHealthProfileMapper;

    @Override
    public ProfileVO getProfile(Long userId) {
        return toProfileVO(findByUserId(userId));
    }

    @Override
    public ProfileVO saveProfile(ProfileSaveRequest request) {
        UserHealthProfile profile = findByUserId(request.getUserId());
        LocalDateTime now = LocalDateTime.now();
        if (profile == null) {
            profile = new UserHealthProfile();
            profile.setCreateTime(now);
        }
        BeanUtils.copyProperties(request, profile);
        profile.setUpdateTime(now);
        persist(profile);
        return toProfileVO(profile);
    }

    @Override
    public ProfileVO updateProfile(ProfileUpdateRequest request) {
        UserHealthProfile profile = findByUserId(request.getUserId());
        LocalDateTime now = LocalDateTime.now();
        if (profile == null) {
            profile = new UserHealthProfile();
            profile.setCreateTime(now);
        }
        BeanUtils.copyProperties(request, profile);
        profile.setUpdateTime(now);
        persist(profile);
        return toProfileVO(profile);
    }

    private UserHealthProfile findByUserId(Long userId) {
        List<UserHealthProfile> profiles = userHealthProfileMapper.selectList(
            new LambdaQueryWrapper<UserHealthProfile>()
                .eq(UserHealthProfile::getUserId, userId)
                .last("limit 1")
        );
        return profiles.isEmpty() ? null : profiles.get(0);
    }

    private void persist(UserHealthProfile profile) {
        if (profile.getId() == null) {
            userHealthProfileMapper.insert(profile);
            return;
        }
        userHealthProfileMapper.updateById(profile);
    }

    private ProfileVO toProfileVO(UserHealthProfile profile) {
        if (profile == null) {
            return null;
        }
        ProfileVO vo = new ProfileVO();
        BeanUtils.copyProperties(profile, vo);
        return vo;
    }
}
