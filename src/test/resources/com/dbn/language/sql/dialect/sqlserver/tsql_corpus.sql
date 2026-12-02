select 1
----
select top 10 * from dbo.customer
----
select top (5) percent with ties id, name from sales.customer order by name
----
select distinct c.id, c.name as customer_name from sales.customer c where c.id > 10 order by c.name desc
----
select c.name, count(*) as cnt from sales.customer c join sales.orders o on o.customer_id = c.id group by c.name having count(*) > 1
----
select * from sales.orders o with (nolock) left join sales.customer c on c.id = o.customer_id
----
select * from sales.customer order by id offset 10 rows fetch next 20 rows only
----
with totals as (select customer_id, sum(amount) total from sales.orders group by customer_id) select * from totals where total > 100
----
select c.id, x.cnt from sales.customer c cross apply (select count(*) cnt from sales.orders o where o.customer_id = c.id) x
----
select c.id, x.cnt from sales.customer c outer apply (select top 1 amount cnt from sales.orders o where o.customer_id = c.id) x
----
select getdate(), isnull(@x, 0), convert(varchar(10), getdate(), 120), cast(1 as nvarchar(max)), len('abc')
----
select row_number() over (partition by customer_id order by order_id) rn from sales.orders
----
select @x = count(*) from sales.orders
----
select * into #tmp from sales.customer
----
select * from #tmp t join ##global g on g.id = t.id
----
select [order], [select] from [dbo].[my table]
----
select N'unicode', 0x1F, 1.5e3, $(var) from dbo.t
----
insert into sales.customer (code, name) values ('a', N'A'), ('b', N'B')
----
insert sales.customer (code, name) select code, name from #tmp
----
insert into sales.customer (code, name) output inserted.id values ('a', 'b')
----
insert into #t exec dbo.get_rows @p = 1
----
update sales.customer set name = 'x', credit = credit + 1 where id = 1
----
update c set c.name = t.name from sales.customer c join #tmp t on t.id = c.id
----
update top (10) sales.customer set credit = 0
----
delete from sales.orders where order_id = 1
----
delete sales.orders output deleted.* where order_id = 1
----
delete o from sales.orders o join sales.customer c on c.id = o.customer_id where c.code = 'x'
----
merge sales.customer as t using #tmp as s on t.id = s.id when matched then update set t.name = s.name when not matched by target then insert (code, name) values (s.code, s.name) when not matched by source then delete;
----
truncate table sales.orders
----
declare @x int = 1, @y nvarchar(100)
----
declare @t table (id int primary key, name nvarchar(50))
----
set @x = @x + 1
----
set nocount on
----
set transaction isolation level read committed
----
if @x > 1 select 1 else select 2
----
if exists (select 1 from sales.customer) begin print 'yes' end else begin print 'no' end
----
while @x < 10 begin set @x = @x + 1 if @x = 5 break end
----
begin try select 1/0 end try begin catch select error_message() end catch
----
begin tran
----
begin transaction t1
----
commit transaction
----
rollback tran
----
save transaction sp1
----
exec dbo.get_customer @id = 1, @name = @n output
----
execute sp_who2
----
exec ('select 1')
----
exec sp_executesql N'select @a', N'@a int', @a = 1
----
print 'hello'
----
raiserror('oops', 16, 1)
----
throw 50000, 'oops', 1
----
return
----
use master
----
select 1
GO
select 2
go 5
----
set nocount on
----
set xact_abort on
----
set ansi_nulls, quoted_identifier on
----
set statistics io on
----
set identity_insert sales.customer on
----
set lock_timeout 1000
----
select name, type, status, [plan] from dbo.t
----
declare c cursor for select id from sales.customer
----
open c
----
fetch next from c into @id
----
close c
----
deallocate c
----
select c.id from sales.customer c where c.id in (select customer_id from sales.orders) and c.name like 'a%'
----
select case when credit > 0 then 'y' else 'n' end as flag, iif(credit > 0, 1, 0) from sales.customer
----
select string_agg(name, ',') within group (order by name) from sales.customer
----
select sum(amount) over (partition by customer_id order by order_id rows between unbounded preceding and current row) from sales.orders
----
select * from sales.customer for json path, root('items')
----
select * from sales.customer option (recompile, maxdop 1)
----
select * from openjson(@json) with (id int '$.id')
----
select dbo.fn_total(c.id) from sales.customer c
----
select * from dbo.fn_rows(1) r
----
select * from sales.customer union all select * from sales.customer except select * from sales.customer
----
waitfor delay '00:00:05'
----
if @x = 1
begin
    update sales.customer set credit = 0 where id = @x
    if @@rowcount = 0 raiserror('none', 16, 1) with nowait
end
else
    print 'skip'
