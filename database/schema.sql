-- Fresh fictional bookstore database; select an empty database first.
CREATE TABLE login (
 id INT AUTO_INCREMENT PRIMARY KEY,
 name VARCHAR(100) NOT NULL UNIQUE,
 email VARCHAR(254) NOT NULL,
 password_hash VARCHAR(255) NOT NULL,
 contact VARCHAR(20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE orders (
 id INT AUTO_INCREMENT PRIMARY KEY,
 customer_id INT NOT NULL,
 book_key VARCHAR(20) NOT NULL,
 book_title VARCHAR(255) NOT NULL,
 price_mmk INT NOT NULL CHECK(price_mmk >= 0),
 recipient_name VARCHAR(100) NOT NULL,
 recipient_email VARCHAR(254) NOT NULL,
 address VARCHAR(255) NOT NULL,
 city VARCHAR(100) NOT NULL,
 created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(customer_id) REFERENCES login(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
