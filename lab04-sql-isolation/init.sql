CREATE TABLE accounts (
    id INT PRIMARY KEY,
    balance DECIMAL(10, 2) NOT NULL
);

CREATE TABLE employees (
    id INT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    salary DECIMAL(10, 2) NOT NULL
);

INSERT INTO accounts (id, balance) VALUES (1, 1000.00);

INSERT INTO employees (id, name, salary) VALUES
    (1, 'Ivan', 4000.00),
    (2, 'Anna', 6000.00);
