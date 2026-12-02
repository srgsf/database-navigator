create procedure sales.get_customer @id int, @name nvarchar(100) output as begin set nocount on; select @name = name from sales.customer where id = @id; end
----
create or alter proc dbo.p (@a int = 1, @b varchar(10) = null) with recompile, execute as owner as
select @a, @b
----
alter procedure dbo.p as return 0
----
create function sales.credit_left(@id int) returns decimal(12,2) as begin return (select credit from sales.customer where id = @id); end
----
create function sales.orders_of(@customer int) returns table as return (select * from sales.orders where customer_id = @customer)
----
create function dbo.tvf(@n int) returns @t table (id int primary key, v nvarchar(10)) with schemabinding as begin insert into @t values (1, 'a'); return; end
----
create trigger sales.tr_orders_audit on sales.orders after insert, update as begin set nocount on; end
----
create or alter trigger trg_ddl on database for create_table, drop_table as print 'ddl'
----
create trigger dbo.tr on dbo.v instead of delete not for replication as delete from dbo.t where id in (select id from deleted)
----
create view sales.v_customer_totals with schemabinding as select c.id, c.name, count_big(*) as cnt from sales.customer c join sales.orders o on o.customer_id = c.id group by c.id, c.name
----
create view dbo.v (a, b) as with x as (select 1 a, 2 b) select a, b from x with check option
----
create table sales.customer (
    id int identity(1,1) constraint pk_customer primary key clustered,
    code varchar(20) not null constraint uq_customer_code unique,
    name nvarchar(100) not null,
    credit decimal(12,2) null constraint ck_customer_credit check (credit >= 0),
    notes nvarchar(max) null,
    created datetime2 not null default sysdatetime(),
    total as credit * 2 persisted,
    rowid uniqueidentifier rowguidcol default newid())
----
create table sales.orders (
    order_id int not null,
    line_no int not null,
    customer_id int not null constraint fk_orders_customer references sales.customer(id) on delete cascade,
    amount money null,
    constraint pk_orders primary key nonclustered (order_id, line_no desc) with (fillfactor = 90) on [primary],
    index ix_amount nonclustered (amount)) on [primary] textimage_on [primary]
----
create table #tmp (id int, name nvarchar(50) collate Latin1_General_CI_AS)
----
create unique nonclustered index ix_orders_customer on sales.orders (customer_id asc) include (amount) where amount is not null with (online = on, data_compression = page)
----
create schema sales authorization dbo
----
create sequence sales.order_seq as bigint start with 1 increment by 1 minvalue 1 no maxvalue cache 50
----
create synonym sales.cust for sales.customer
----
create synonym dbo.remote for srv.db.dbo.tbl
----
create type dbo.phone from varchar(20) not null
----
create type dbo.id_list as table (id int not null primary key)
----
alter table sales.customer add email nvarchar(200) null, constraint ck_email check (email like '%@%')
----
alter table sales.customer alter column name nvarchar(200) not null
----
alter table sales.customer drop column if exists email, constraint ck_email
----
alter table sales.orders with check check constraint all
----
alter table sales.orders nocheck constraint fk_orders_customer
----
alter table sales.orders disable trigger all
----
alter index all on sales.orders rebuild with (online = on)
----
alter schema sales transfer dbo.t
----
alter sequence sales.order_seq restart with 100
----
drop table if exists sales.orders, sales.customer
----
drop procedure dbo.p
----
drop proc if exists dbo.p
----
drop function sales.credit_left
----
drop view sales.v_customer_totals
----
drop trigger sales.tr_orders_audit
----
drop index ix_orders_customer on sales.orders
----
drop sequence sales.order_seq
----
drop synonym sales.cust
----
drop schema sales
----
drop type dbo.phone
----
create login app with password = 'x'
----
create user app for login app with default_schema = dbo
