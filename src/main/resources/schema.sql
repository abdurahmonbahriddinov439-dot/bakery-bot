

CREATE TABLE IF NOT EXISTS users (
    id          BIGSERIAL PRIMARY KEY,
    telegram_id BIGINT       NOT NULL UNIQUE,
    full_name   VARCHAR(255),
    username    VARCHAR(255),
    phone       VARCHAR(20),
    latitude    DOUBLE PRECISION,
    longitude   DOUBLE PRECISION,
    role        VARCHAR(20)  NOT NULL DEFAULT 'CLIENT',
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS breads (
    id           BIGSERIAL PRIMARY KEY,
    name         VARCHAR(100) NOT NULL UNIQUE,
    description  TEXT,
    price        NUMERIC(10, 2) NOT NULL,
    photo_file_id VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS orders (
    id           BIGSERIAL PRIMARY KEY,
    order_number INT          NOT NULL UNIQUE,
    user_id      BIGINT       NOT NULL REFERENCES users(id),
    phone        VARCHAR(20),
    latitude     DOUBLE PRECISION,
    longitude    DOUBLE PRECISION,
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS order_items (
    id       BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    bread_id BIGINT NOT NULL REFERENCES breads(id),
    quantity INT    NOT NULL CHECK (quantity > 0)
);

INSERT INTO breads (name, description, price) VALUES
  ('Tandir',        'Tandirda pishirilgan issiq non',     1500.00),
  ('Patir',         'Yupqa va mazali patir non',          1200.00),
  ('Buxanka',       'Oddiy kundalik buxanka non',          900.00),
  ('Farg''ona noni','Farg''ona usulida tayyorlangan non', 1100.00)
ON CONFLICT (name) DO NOTHING;
