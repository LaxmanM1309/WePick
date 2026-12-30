-- Run using PostgreSQL admin/pgAdmin, connected to database postgres.
-- Existing M03 setup must already have the role wepick_user.
-- Execute each CREATE DATABASE separately, outside a transaction.
-- Skip a statement if that database already exists.
CREATE DATABASE wepick_bookings OWNER wepick_user;
CREATE DATABASE wepick_drivers OWNER wepick_user;
