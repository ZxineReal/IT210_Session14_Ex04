package com.example.session14_ex04.repository;

import com.example.session14_ex04.model.Product;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.stereotype.Repository;

@Repository
public class ProductRepository {

    private final SessionFactory sessionFactory;

    public ProductRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public Product findById(Long id) {
        Session session = null;

        try {
            session = sessionFactory.openSession();
            return session.get(Product.class, id);
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    public void update(Product product) {
        Session session = null;
        Transaction transaction = null;

        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();
            session.update(product);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            throw new RuntimeException("Lỗi khi cập nhật product: " + e.getMessage());
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    public Product findByIdWithLock(Long id) {
        Session session = null;

        try {
            session = sessionFactory.openSession();
            return session.get(Product.class, id);
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }
}