package org.chdtu.service;

import org.chdtu.entity.User;
import org.chdtu.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public void updateStats(Long winnerId, Long loserId) {
        if (winnerId != null) {
            userRepository.findById(winnerId).ifPresent(u -> {
                u.addWin();
                userRepository.save(u);
            });
        }
        if (loserId != null) {
            userRepository.findById(loserId).ifPresent(u -> {
                u.addLoss();
                userRepository.save(u);
            });
        }
    }
}