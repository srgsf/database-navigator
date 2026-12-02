PROCEDURE sales.get_customer @id int, @name nvarchar(100) OUTPUT AS BEGIN SELECT @name = name FROM sales.customer WHERE id = @id; END
----
PROC dbo.p
    @a int = 1
AS
BEGIN
    SET NOCOUNT ON;
    IF @a > 0
        SELECT 1
    ELSE
        THROW 50000, 'neg', 1;
END
----
FUNCTION sales.credit_left(@id int) RETURNS decimal(12,2) AS BEGIN RETURN (SELECT credit FROM sales.customer WHERE id = @id); END
----
FUNCTION sales.orders_of(@customer int) RETURNS TABLE AS RETURN (SELECT * FROM sales.orders WHERE customer_id = @customer);
----
TRIGGER sales.tr_orders_audit ON sales.orders AFTER INSERT, UPDATE AS BEGIN SET NOCOUNT ON; END
----
select 1
