package com.compo.mdm.repository;

import com.compo.mdm.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "ORDER BY n.status ASC, n.createdAt DESC")
    Page<Notification> findByUserIdOrderByStatusAndCreatedAt(
        @Param("userId") UUID userId, 
        Pageable pageable
    );
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "AND n.status = :status " +
           "ORDER BY n.createdAt DESC")
    Page<Notification> findByUserIdAndStatus(
        @Param("userId") UUID userId,
        @Param("status") Notification.Status status,
        Pageable pageable
    );
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "AND n.type = :type " +
           "ORDER BY n.createdAt DESC")
    Page<Notification> findByUserIdAndType(
        @Param("userId") UUID userId,
        @Param("type") Notification.Type type,
        Pageable pageable
    );
    
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.user.id = :userId " +
           "AND n.status = 'UNREAD'")
    long countUnreadByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT n FROM Notification n WHERE n.user.id = :userId " +
           "AND n.status = 'UNREAD'")
    List<Notification> findUnreadByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT n FROM Notification n WHERE n.createdAt < :cutoffDate")
    List<Notification> findOldNotifications(@Param("cutoffDate") LocalDateTime cutoffDate);
    
    @Modifying
    @Query("UPDATE Notification n SET n.status = 'READ', n.readAt = :readAt " +
           "WHERE n.user.id = :userId AND n.status = 'UNREAD'")
    int markAllAsRead(@Param("userId") UUID userId, @Param("readAt") LocalDateTime readAt);
}
