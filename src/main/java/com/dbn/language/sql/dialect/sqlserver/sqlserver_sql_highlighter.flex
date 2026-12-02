package com.dbn.language.sql.dialect.sqlserver;

import com.dbn.language.common.SharedTokenTypeBundle;
import com.dbn.language.common.TokenTypeBundle;
import com.intellij.lexer.FlexLexer;
import com.intellij.psi.tree.IElementType;

%%

%class SqlServerSQLHighlighterFlexLexer
%implements FlexLexer
%public
%final
%unicode
%ignorecase
%function advance
%type IElementType
%eof{ return;
%eof}


%{
    private TokenTypeBundle tt;
    private SharedTokenTypeBundle stt;
    public SqlServerSQLHighlighterFlexLexer(TokenTypeBundle tt) {
        this.tt = tt;
        this.stt = tt.getSharedTokenTypes();
    }
%}

WHITE_SPACE= {white_space_char}|{line_terminator}
line_terminator = \r|\n|\r\n
input_character = [^\r\n]
white_space = [ \t\f]
white_space_char= [ \n\r\t\f]
ws  = {WHITE_SPACE}+
wso = {WHITE_SPACE}*

comment_tail =([^"*"]*("*"+[^"*""/"])?)*("*"+"/")?
BLOCK_COMMENT=("/*"[^]{comment_tail})|"/*"
LINE_COMMENT = "--" {input_character}*

identifier_start = [:jletter:]|"_"|"#"
identifier_part = [:jletterdigit:]|"_"|"@"|"#"|"$"
IDENTIFIER = {identifier_start} {identifier_part}*
// [bracketed] (with "]]" escape) and "double quoted" identifiers
QUOTED_IDENTIFIER = ("["([^\]\r\n]|"]]")*"]") | ("\""([^\"\r\n]|"\"\"")*"\"")

// '...' with '' escape, optional N (unicode) prefix
string_simple_quoted = "'"([^\']|"''"|{WHITE_SPACE})*"'"?
STRING = "n"?{string_simple_quoted}

sign = "+"|"-"
digit = [0-9]
INTEGER = {digit}+("e"{sign}?{digit}+)?
NUMBER = {INTEGER}?"."{digit}+(("e"{sign}?{digit}+)|(("f"|"d"){ws}))?
BINARY = "0x"[0-9a-fA-F]*

// @local, @@global and sqlcmd $(variables)
VARIABLE = ("@"|"@@"){identifier_part}+ | "$("[^)\r\n]*")"

operator_equals             = "="
operator_not_equals         = (("!"|"^"){wso}"=")|("<"{wso}">")
operator_greater_than       = ">"
operator_greater_equal_than = ">"{wso}"="
operator_less_than          = "<"
operator_less_equal_than    = ">"{wso}"="
OPERATOR                    = {operator_equals}|{operator_not_equals}|{operator_greater_than}|{operator_greater_equal_than}|{operator_less_than}|{operator_less_equal_than}


SQL_KEYWORD = "absent"|"absolute"|"action"|"add"|"after"|"all"|"allocate"|"allow_page_locks"|"allow_row_locks"|"alter"|"and"|"any"|"append"|"apply"|"as"|"asc"|"asensitive"|"assertion"|"at"|"authorization"|"auto"|"backup"|"before"|"begin"|"between"|"both"|"break"|"browse"|"bulk"|"by"|"cache"|"call"|"caller"|"cascade"|"cascaded"|"case"|"cast"|"catalog"|"catch"|"characteristics"|"character_set_catalog"|"character_set_name"|"character_set_schema"|"check"|"checkpoint"|"close"|"clustered"|"collate"|"collation"|"collation_catalog"|"collation_name"|"collation_schema"|"column"|"columns"|"columnstore"|"commit"|"committed"|"compute"|"concurrent"|"condition"|"connect"|"connection"|"constraint"|"constraints"|"continue"|"convert"|"corresponding"|"create"|"cross"|"current"|"cursor"|"cycle"|"data"|"database"|"data_compression"|"datetime_interval_code"|"datetime_interval_precision"|"day"|"dbcc"|"deallocate"|"declare"|"default"|"default_schema"|"deferrable"|"deferred"|"delay"|"delete"|"deleted"|"deny"|"desc"|"describe"|"descriptor"|"deterministic"|"diagnostics"|"disable"|"disconnect"|"disk"|"distinct"|"distributed"|"do"|"domain"|"drop"|"drop_existing"|"dump"|"each"|"elements"|"else"|"elseif"|"enable"|"encryption"|"end"|"errlvl"|"escape"|"except"|"exec"|"execute"|"exists"|"exit"|"expand"|"expansion"|"explicit"|"external"|"false"|"fast"|"fetch"|"file"|"filestream"|"filestream_on"|"fillfactor"|"first"|"following"|"for"|"force"|"forcescan"|"forceseek"|"foreign"|"from"|"full"|"function"|"get"|"global"|"go"|"goto"|"grant"|"group"|"handler"|"hash"|"having"|"high"|"hold"|"holdlock"|"hour"|"identity"|"identitycol"|"identity_insert"|"if"|"ignore_dup_key"|"immediate"|"in"|"include"|"include_null_values"|"increment"|"index"|"indicator"|"initially"|"inline"|"inner"|"inout"|"input"|"insensitive"|"insert"|"inserted"|"instead"|"intersect"|"into"|"io"|"is"|"isolation"|"iterate"|"join"|"keep"|"keepdefaults"|"keepfixed"|"keepidentity"|"key"|"kill"|"language"|"last"|"leading"|"leave"|"left"|"level"|"like"|"lineno"|"load"|"local"|"lock"|"login"|"long"|"loop"|"low"|"mark"|"match"|"matched"|"maxdop"|"maxvalue"|"member"|"merge"|"microsecond"|"minute"|"minvalue"|"mod"|"mode"|"modifies"|"month"|"name"|"names"|"national"|"native_compilation"|"natural"|"next"|"no"|"nocheck"|"noexpand"|"nolock"|"nonclustered"|"none"|"normal"|"not"|"nowait"|"null"|"nullable"|"of"|"off"|"offset"|"offsets"|"oj"|"on"|"online"|"only"|"open"|"optimize"|"option"|"optionally"|"or"|"order"|"out"|"outer"|"output"|"over"|"overlaps"|"owner"|"pad"|"pad_index"|"paglock"|"partial"|"partition"|"password"|"path"|"percent"|"persisted"|"pivot"|"plan"|"preceding"|"precision"|"prepare"|"preserve"|"prev"|"primary"|"print"|"prior"|"privileges"|"proc"|"procedure"|"profile"|"public"|"query"|"raiserror"|"range"|"raw"|"read"|"readcommitted"|"readcommittedlock"|"readonly"|"readpast"|"reads"|"readtext"|"readuncommitted"|"read_only"|"read_write"|"rebuild"|"recompile"|"reconfigure"|"references"|"relative"|"release"|"rename"|"reorganize"|"repeat"|"repeatable"|"repeatableread"|"replication"|"restart"|"restore"|"restrict"|"result"|"return"|"returned_length"|"returned_octet_length"|"returns"|"revert"|"revoke"|"right"|"role"|"rollback"|"root"|"row"|"rowcount"|"rowguidcol"|"rowlock"|"rows"|"rule"|"save"|"scale"|"schema"|"schemabinding"|"schemas"|"scroll"|"second"|"securityaudit"|"select"|"self"|"sensitive"|"separator"|"sequence"|"serializable"|"server"|"session"|"set"|"seterror"|"sets"|"setuser"|"share"|"show"|"shutdown"|"simple"|"size"|"snapshot"|"some"|"sort_in_tempdb"|"source"|"space"|"sparse"|"specific"|"sql"|"sqlexception"|"sqlstate"|"sqlwarning"|"start"|"starting"|"statistics"|"statistics_norecompute"|"synonym"|"table"|"tablesample"|"tablock"|"tablockx"|"target"|"temporary"|"textimage_on"|"textsize"|"then"|"throw"|"ties"|"timezone_hour"|"timezone_minute"|"to"|"top"|"trailing"|"tran"|"transaction"|"transfer"|"translate"|"translation"|"trigger"|"true"|"truncate"|"try"|"tsequal"|"type"|"unbounded"|"uncommitted"|"undefined"|"undo"|"union"|"unique"|"unknown"|"unnamed"|"unpivot"|"update"|"updatetext"|"updlock"|"usage"|"use"|"using"|"value"|"values"|"varcharacter"|"varying"|"view"|"views"|"waitfor"|"when"|"where"|"while"|"with"|"within"|"without"|"without_array_wrapper"|"work"|"write"|"writetext"|"xlock"|"xsinil"|"year"|"zone"
SQL_FUNCTION = "abs"|"acos"|"adddate"|"addtime"|"aes_decrypt"|"aes_encrypt"|"against"|"approx_count_distinct"|"app_name"|"ascii"|"asin"|"atan"|"atan2"|"avg"|"benchmark"|"bin"|"bit_and"|"bit_length"|"bit_or"|"bit_xor"|"ceil"|"ceiling"|"character_length"|"charindex"|"charset"|"char_length"|"checksum"|"choose"|"coalesce"|"coercibility"|"columnproperty"|"col_length"|"col_name"|"compress"|"concat"|"concat_ws"|"connection_id"|"contains"|"containstable"|"conv"|"convert_tz"|"cos"|"cot"|"count"|"count_big"|"crc32"|"cume_dist"|"curdate"|"current_date"|"current_time"|"current_timestamp"|"current_user"|"curtime"|"databasepropertyex"|"datalength"|"dateadd"|"datediff"|"datediff_big"|"datefromparts"|"datename"|"datepart"|"datetime2fromparts"|"datetrunc"|"date_add"|"date_format"|"date_sub"|"dayname"|"dayofmonth"|"dayofweek"|"dayofyear"|"day_hour"|"day_microsecond"|"day_minute"|"day_second"|"db_id"|"db_name"|"decode"|"decompress"|"degrees"|"dense_rank"|"des_decrypt"|"des_encrypt"|"elt"|"encode"|"encrypt"|"eomonth"|"error_line"|"error_message"|"error_number"|"error_procedure"|"error_severity"|"error_state"|"exp"|"export_set"|"extract"|"field"|"find_in_set"|"first_value"|"floor"|"fn_second_microsecond"|"format"|"formatmessage"|"found_rows"|"freetext"|"freetexttable"|"from_days"|"from_unixtime"|"getdate"|"getutcdate"|"get_format"|"get_lock"|"greatest"|"grouping"|"group_concat"|"hashbytes"|"has_perms_by_name"|"hex"|"host_name"|"hour_microsecond"|"hour_minute"|"hour_second"|"ident_current"|"ident_incr"|"ident_seed"|"ifnull"|"iif"|"inet_aton"|"inet_ntoa"|"instr"|"isdate"|"isjson"|"isnull"|"isnumeric"|"is_free_lock"|"is_member"|"is_rolemember"|"is_used_lock"|"json_array"|"json_modify"|"json_object"|"json_path_exists"|"json_query"|"json_value"|"lag"|"last_day"|"last_insert_id"|"last_value"|"lcase"|"lead"|"least"|"len"|"length"|"ln"|"load_file"|"localtime"|"localtimestamp"|"locate"|"log"|"log10"|"log2"|"lower"|"lpad"|"ltrim"|"makedate"|"maketime"|"make_set"|"master_pos_wait"|"max"|"md5"|"mid"|"min"|"minute_microsecond"|"minute_second"|"monthname"|"name_const"|"newid"|"newsequentialid"|"not_like"|"not_regexp"|"now"|"ntile"|"nullif"|"objectproperty"|"object_definition"|"object_id"|"object_name"|"object_schema_name"|"oct"|"octet_length"|"old_password"|"opendatasource"|"openquery"|"openrowset"|"openxml"|"ord"|"original_login"|"parse"|"patindex"|"percentile_cont"|"percentile_disc"|"percent_rank"|"period_add"|"period_diff"|"pi"|"position"|"pow"|"power"|"quarter"|"quote"|"quotename"|"radians"|"rand"|"rank"|"release_lock"|"replace"|"replicate"|"reverse"|"round"|"rowcount_big"|"row_count"|"row_number"|"rpad"|"rtrim"|"schema_id"|"schema_name"|"scope_identity"|"second_microsecond"|"sec_to_time"|"semantickeyphrasetable"|"semanticsimilaritydetailstable"|"semanticsimilaritytable"|"serverproperty"|"session_user"|"sha"|"sha1"|"sha2"|"sign"|"sin"|"sleep"|"soundex"|"sounds_like"|"sqrt"|"square"|"std"|"stddev"|"stddev_pop"|"stddev_samp"|"stdev"|"str"|"strcmp"|"string_agg"|"string_escape"|"str_to_date"|"stuff"|"subdate"|"substr"|"substring"|"substring_index"|"subtime"|"sum"|"suser_name"|"suser_sname"|"switchoffset"|"sysdate"|"sysdatetime"|"sysdatetimeoffset"|"system_user"|"sysutcdatetime"|"tan"|"timediff"|"timestampadd"|"timestampdiff"|"time_format"|"time_to_sec"|"todatetimeoffset"|"to_days"|"trim"|"try_cast"|"try_convert"|"try_parse"|"type_name"|"ucase"|"uncompress"|"uncompressed_length"|"unhex"|"unicode"|"unix_timestamp"|"upper"|"user"|"user_name"|"utc_date"|"utc_time"|"utc_timestamp"|"uuid"|"uuid_short"|"var"|"variance"|"var_pop"|"var_samp"|"version"|"week"|"weekday"|"weekofyear"|"weight_string"|"xact_state"|"yearweek"|"year_month"
SQL_DATATYPE = "bigint"|"binary"|"bit"|"char"|"character"|"date"|"datetime"|"datetime2"|"datetimeoffset"|"dec"|"decimal"|"double"|"float"|"geography"|"geometry"|"hierarchyid"|"image"|"int"|"integer"|"interval"|"json"|"money"|"nchar"|"ntext"|"numeric"|"nvarchar"|"real"|"rowversion"|"smalldatetime"|"smallint"|"smallmoney"|"sql_variant"|"sysname"|"text"|"time"|"timestamp"|"tinyint"|"uniqueidentifier"|"varbinary"|"varchar"|"vector"|"xml"

%state DIV
%%

{VARIABLE}          { return tt.variable; }

{WHITE_SPACE}+      { return stt.whiteSpace; }

{BLOCK_COMMENT}     { return stt.blockComment; }
{LINE_COMMENT}      { return stt.lineComment; }

{BINARY}            { return stt.number; }
{INTEGER}           { return stt.integer; }
{NUMBER}            { return stt.number; }
{STRING}            { return stt.string; }

{SQL_FUNCTION}      { return tt.function;}
//{SQL_PARAMETER}         { return tt.parameter;}

{SQL_DATATYPE}      { return tt.dataType; }
{SQL_KEYWORD}       { return tt.keyword; }
{OPERATOR}          { return tt.operator; }


{IDENTIFIER}        { return stt.identifier; }
{QUOTED_IDENTIFIER} { return stt.identifier; }


"("                 { return stt.chrLeftParenthesis; }
")"                 { return stt.chrRightParenthesis; }
"["                 { return stt.chrLeftBracket; }
"]"                 { return stt.chrRightBracket; }

.                   { return stt.identifier; }
