-- FindIt Cloud MySQL 8+ Table Schema (Railway / Render Compatible)
-- Run directly inside your target cloud database (e.g., Railway MYSQLDATABASE) without CREATE DATABASE / USE.

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone_number VARCHAR(30) NULL,
    profile_image_url VARCHAR(500) NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role_status (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    public_code VARCHAR(24) NOT NULL,
    type VARCHAR(10) NOT NULL,
    title VARCHAR(150) NOT NULL,
    category VARCHAR(30) NOT NULL,
    description TEXT NOT NULL,
    private_verification_note TEXT NULL,
    location VARCHAR(200) NOT NULL,
    incident_date DATE NOT NULL,
    image_url VARCHAR(500) NULL,
    status VARCHAR(25) NOT NULL DEFAULT 'ACTIVE',
    moderation_note VARCHAR(500) NULL,
    reporter_id BIGINT NOT NULL,
    reviewed_by_id BIGINT NULL,
    reviewed_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_items_public_code UNIQUE (public_code),
    CONSTRAINT fk_items_reporter FOREIGN KEY (reporter_id) REFERENCES users(id),
    CONSTRAINT fk_items_reviewed_by FOREIGN KEY (reviewed_by_id) REFERENCES users(id),
    INDEX idx_items_type_status_category (type, status, category),
    INDEX idx_items_incident_date (incident_date),
    INDEX idx_items_reporter (reporter_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS conversations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NOT NULL,
    starter_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    last_message_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_conversation_item_starter UNIQUE (item_id, starter_id),
    CONSTRAINT fk_conversations_item FOREIGN KEY (item_id) REFERENCES items(id),
    CONSTRAINT fk_conversations_starter FOREIGN KEY (starter_id) REFERENCES users(id),
    CONSTRAINT fk_conversations_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    INDEX idx_conversations_starter (starter_id),
    INDEX idx_conversations_owner (owner_id),
    INDEX idx_conversations_last_msg (last_message_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conversation_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    is_read BIT(1) NOT NULL DEFAULT b'0',
    read_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_messages_conversation FOREIGN KEY (conversation_id) REFERENCES conversations(id),
    CONSTRAINT fk_messages_sender FOREIGN KEY (sender_id) REFERENCES users(id),
    INDEX idx_messages_conv_created (conversation_id, created_at),
    INDEX idx_messages_conv_read (conversation_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS claims (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NOT NULL,
    claimant_id BIGINT NOT NULL,
    ownership_details TEXT NOT NULL,
    additional_info_request TEXT NULL,
    additional_info_response TEXT NULL,
    rejection_reason VARCHAR(500) NULL,
    status VARCHAR(35) NOT NULL DEFAULT 'PENDING',
    reviewed_by_id BIGINT NULL,
    reviewed_at DATETIME(6) NULL,
    completed_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_claims_item FOREIGN KEY (item_id) REFERENCES items(id),
    CONSTRAINT fk_claims_claimant FOREIGN KEY (claimant_id) REFERENCES users(id),
    CONSTRAINT fk_claims_reviewed_by FOREIGN KEY (reviewed_by_id) REFERENCES users(id),
    INDEX idx_claims_item_status (item_id, status),
    INDEX idx_claims_claimant (claimant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS content_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NULL,
    claim_id BIGINT NULL,
    reporter_id BIGINT NOT NULL,
    reason VARCHAR(150) NOT NULL,
    details TEXT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    admin_notes VARCHAR(500) NULL,
    resolved_by_id BIGINT NULL,
    resolved_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_reports_item FOREIGN KEY (item_id) REFERENCES items(id),
    CONSTRAINT fk_reports_claim FOREIGN KEY (claim_id) REFERENCES claims(id),
    CONSTRAINT fk_reports_reporter FOREIGN KEY (reporter_id) REFERENCES users(id),
    CONSTRAINT fk_reports_resolved_by FOREIGN KEY (resolved_by_id) REFERENCES users(id),
    INDEX idx_reports_status (status),
    INDEX idx_reports_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_type VARCHAR(20) NOT NULL,
    entity_id BIGINT NOT NULL,
    action VARCHAR(60) NOT NULL,
    from_status VARCHAR(40) NULL,
    to_status VARCHAR(40) NULL,
    actor_id BIGINT NULL,
    note VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vibe_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    display_alias VARCHAR(80) NULL,
    department VARCHAR(100) NOT NULL,
    campus_year VARCHAR(40) NOT NULL,
    intent VARCHAR(30) NOT NULL DEFAULT 'CAMPUS_DATING',
    bio TEXT NOT NULL,
    interests VARCHAR(500) NOT NULL,
    favorite_food VARCHAR(150) NULL,
    vibe_prompt VARCHAR(250) NULL,
    image_url VARCHAR(500) NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_vibe_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_vibe_profiles_user FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_vibe_profiles_active_intent (active, intent)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vibe_matches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sender_id BIGINT NOT NULL,
    receiver_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    intro_note VARCHAR(400) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_vibe_matches_pair UNIQUE (sender_id, receiver_id),
    CONSTRAINT fk_vibe_matches_sender FOREIGN KEY (sender_id) REFERENCES users(id),
    CONSTRAINT fk_vibe_matches_receiver FOREIGN KEY (receiver_id) REFERENCES users(id),
    INDEX idx_vibe_matches_receiver_status (receiver_id, status),
    INDEX idx_vibe_matches_sender_status (sender_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS canteen_spots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    campus_zone VARCHAR(120) NOT NULL,
    description VARCHAR(400) NOT NULL,
    food_options VARCHAR(600) NOT NULL,
    seating_vibe VARCHAR(120) NOT NULL,
    image_url VARCHAR(500) NULL,
    active BIT(1) NOT NULL DEFAULT b'1',
    INDEX idx_canteen_spots_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS canteen_bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_code VARCHAR(24) NOT NULL,
    canteen_spot_id BIGINT NOT NULL,
    requester_id BIGINT NOT NULL,
    partner_id BIGINT NOT NULL,
    food_choice VARCHAR(180) NOT NULL,
    booking_date DATE NOT NULL,
    time_slot VARCHAR(40) NOT NULL,
    table_preference VARCHAR(80) NULL,
    note VARCHAR(400) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_canteen_booking_code UNIQUE (booking_code),
    CONSTRAINT fk_canteen_bookings_spot FOREIGN KEY (canteen_spot_id) REFERENCES canteen_spots(id),
    CONSTRAINT fk_canteen_bookings_requester FOREIGN KEY (requester_id) REFERENCES users(id),
    CONSTRAINT fk_canteen_bookings_partner FOREIGN KEY (partner_id) REFERENCES users(id),
    INDEX idx_canteen_bookings_requester (requester_id),
    INDEX idx_canteen_bookings_partner (partner_id),
    INDEX idx_canteen_bookings_date (booking_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
