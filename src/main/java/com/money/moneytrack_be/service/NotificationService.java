package com.money.moneytrack_be.service;

import com.money.moneytrack_be.entity.Notification;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.NotificationRepository;
import com.money.moneytrack_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Page<Notification> getNotifications(String userEmail, boolean unreadOnly, Pageable pageable) {
        User user = getUser(userEmail);
        return unreadOnly
                ? notificationRepository.findByUserAndReadFalse(user, pageable)
                : notificationRepository.findByUser(user, pageable);
    }

    @Transactional(readOnly = true)
    public long countUnread(String userEmail) {
        return notificationRepository.countByUserAndReadFalse(getUser(userEmail));
    }

    @Transactional
    public Notification markRead(String userEmail, Long id) {
        Notification notification = getOwned(userEmail, id);
        notification.setRead(true);
        return notificationRepository.save(notification);
    }

    @Transactional
    public int markAllRead(String userEmail) {
        return notificationRepository.markAllRead(getUser(userEmail));
    }

    @Transactional
    public void delete(String userEmail, Long id) {
        notificationRepository.delete(getOwned(userEmail, id));
    }

    private Notification getOwned(String userEmail, Long id) {
        return notificationRepository.findByIdAndUser(id, getUser(userEmail))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông báo với id: " + id));
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
