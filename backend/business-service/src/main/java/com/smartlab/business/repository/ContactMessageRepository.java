package com.smartlab.business.repository;

import com.smartlab.business.entity.ContactMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {

    @Query("""
            SELECT c FROM ContactMessage c
            WHERE (:unreadOnly = false OR c.read = false)
              AND (:starredOnly = false OR c.starred = true)
              AND (:search IS NULL OR :search = ''
                   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.subject) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY c.createdAt DESC
            """)
    Page<ContactMessage> search(@Param("unreadOnly") boolean unreadOnly,
                                @Param("starredOnly") boolean starredOnly,
                                @Param("search") String search,
                                Pageable pageable);
}
