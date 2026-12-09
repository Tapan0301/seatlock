package com.seatlock.notification.repository;

import com.seatlock.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByEventUid(String eventUid);

    List<Notification> findTop50ByUserIdOrderByIdDesc(String userId);

    List<Notification> findByBookingId(Long bookingId);
}