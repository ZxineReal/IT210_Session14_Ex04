package com.example.session14_ex04.repository;

import com.example.session14_ex04.model.Order;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class OrderRepository {

    private final SessionFactory sessionFactory;

    public OrderRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public Order save(Order order) {
        Session session = null;
        Transaction transaction = null;

        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();
            session.persist(order);
            transaction.commit();
            return order;
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            throw new RuntimeException("Lỗi khi lưu order: " + e.getMessage());
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    public Order findById(Long id) {
        Session session = null;

        try {
            session = sessionFactory.openSession();
            return session.get(Order.class, id);
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    public void update(Order order) {
        Session session = null;
        Transaction transaction = null;

        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();
            session.update(order);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            throw new RuntimeException("Lỗi khi cập nhật order: " + e.getMessage());
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    public List<Order> findExpiredPendingOrders() {
        Session session = null;

        try {
            session = sessionFactory.openSession();
            return session.createQuery(
                            "FROM Order WHERE status = 'PENDING' AND expiredAt < :now", Order.class)
                    .setParameter("now", LocalDateTime.now())
                    .getResultList();
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    public List<Order> findByUserIdAndStatus(Long userId, String status) {
        Session session = null;

        try {
            session = sessionFactory.openSession();
            return session.createQuery(
                            "FROM Order WHERE userId = :userId AND status = :status", Order.class)
                    .setParameter("userId", userId)
                    .setParameter("status", status)
                    .getResultList();
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }
}