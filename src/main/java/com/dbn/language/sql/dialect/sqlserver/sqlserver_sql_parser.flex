package com.dbn.language.sql.dialect.sqlserver;

import com.dbn.language.common.SharedTokenTypeBundle;
import com.dbn.language.common.TokenTypeBundle;
import com.intellij.lexer.FlexLexer;
import com.intellij.psi.tree.IElementType;

%%

%class SqlServerSQLParserFlexLexer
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
    public SqlServerSQLParserFlexLexer(TokenTypeBundle tt) {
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

%state DIV
%%

{WHITE_SPACE}+     { return stt.whiteSpace; }

{BLOCK_COMMENT}    { return stt.blockComment; }
{LINE_COMMENT}     { return stt.lineComment; }

{VARIABLE}         { return stt.variable; }
{BINARY}           { return stt.number; }
{INTEGER}          { return stt.integer; }
{NUMBER}           { return stt.number; }
{STRING}           { return stt.string; }

"("{wso}"+"{wso}")"  {return tt.getTokenType("CT_OUTER_JOIN");}

"="{wso}"="      { return tt.getOperatorTokenType(0); }
"|"{wso}"|"      { return tt.getOperatorTokenType(1); }
"<"{wso}"="      { return tt.getOperatorTokenType(2); }
">"{wso}"="      { return tt.getOperatorTokenType(3); }
"<"{wso}">"      { return tt.getOperatorTokenType(4); }
"!"{wso}"="      { return tt.getOperatorTokenType(5); }
":"{wso}"="      { return tt.getOperatorTokenType(6); }
"="{wso}">"      { return tt.getOperatorTokenType(7); }

"@" {return tt.getCharacterTokenType(0);}
":" {return tt.getCharacterTokenType(1);}
"," {return tt.getCharacterTokenType(2);}
"." {return tt.getCharacterTokenType(3);}
"=" {return tt.getCharacterTokenType(4);}
"!" {return tt.getCharacterTokenType(5);}
">" {return tt.getCharacterTokenType(6);}
"#" {return tt.getCharacterTokenType(7);}
"[" {return tt.getCharacterTokenType(8);}
"{" {return tt.getCharacterTokenType(9);}
"(" {return tt.getCharacterTokenType(10);}
"<" {return tt.getCharacterTokenType(11);}
"-" {return tt.getCharacterTokenType(12);}
"%" {return tt.getCharacterTokenType(13);}
"+" {return tt.getCharacterTokenType(14);}
"]" {return tt.getCharacterTokenType(15);}
"}" {return tt.getCharacterTokenType(16);}
")" {return tt.getCharacterTokenType(17);}
";" {return tt.getCharacterTokenType(18);}
"/" {return tt.getCharacterTokenType(19);}
"*" {return tt.getCharacterTokenType(20);}
"|" {return tt.getCharacterTokenType(21);}





// MARKER_BEGIN_DATATYPES
"bigint" {return tt.dtt(0);}
"binary" {return tt.dtt(1);}
"bit" {return tt.dtt(2);}
"char" {return tt.dtt(3);}
"character" {return tt.dtt(4);}
"date" {return tt.dtt(5);}
"datetime" {return tt.dtt(6);}
"datetime2" {return tt.dtt(7);}
"datetimeoffset" {return tt.dtt(8);}
"dec" {return tt.dtt(9);}
"decimal" {return tt.dtt(10);}
"double" {return tt.dtt(11);}
"float" {return tt.dtt(12);}
"geography" {return tt.dtt(13);}
"geometry" {return tt.dtt(14);}
"hierarchyid" {return tt.dtt(15);}
"image" {return tt.dtt(16);}
"int" {return tt.dtt(17);}
"integer" {return tt.dtt(18);}
"interval" {return tt.dtt(19);}
"json" {return tt.dtt(20);}
"money" {return tt.dtt(21);}
"nchar" {return tt.dtt(22);}
"ntext" {return tt.dtt(23);}
"numeric" {return tt.dtt(24);}
"nvarchar" {return tt.dtt(25);}
"real" {return tt.dtt(26);}
"rowversion" {return tt.dtt(27);}
"smalldatetime" {return tt.dtt(28);}
"smallint" {return tt.dtt(29);}
"smallmoney" {return tt.dtt(30);}
"sql_variant" {return tt.dtt(31);}
"sysname" {return tt.dtt(32);}
"text" {return tt.dtt(33);}
"time" {return tt.dtt(34);}
"timestamp" {return tt.dtt(35);}
"tinyint" {return tt.dtt(36);}
"uniqueidentifier" {return tt.dtt(37);}
"varbinary" {return tt.dtt(38);}
"varchar" {return tt.dtt(39);}
"vector" {return tt.dtt(40);}
"xml" {return tt.dtt(41);}
// MARKER_END_DATATYPES


// MARKER_BEGIN_KEYWORDS
"absent" {return tt.ktt(0);}
"absolute" {return tt.ktt(1);}
"action" {return tt.ktt(2);}
"add" {return tt.ktt(3);}
"after" {return tt.ktt(4);}
"all" {return tt.ktt(5);}
"allocate" {return tt.ktt(6);}
"allow_page_locks" {return tt.ktt(7);}
"allow_row_locks" {return tt.ktt(8);}
"alter" {return tt.ktt(9);}
"and" {return tt.ktt(10);}
"any" {return tt.ktt(11);}
"append" {return tt.ktt(12);}
"apply" {return tt.ktt(13);}
"as" {return tt.ktt(14);}
"asc" {return tt.ktt(15);}
"asensitive" {return tt.ktt(16);}
"assertion" {return tt.ktt(17);}
"at" {return tt.ktt(18);}
"authorization" {return tt.ktt(19);}
"auto" {return tt.ktt(20);}
"backup" {return tt.ktt(21);}
"before" {return tt.ktt(22);}
"begin" {return tt.ktt(23);}
"between" {return tt.ktt(24);}
"both" {return tt.ktt(25);}
"break" {return tt.ktt(26);}
"browse" {return tt.ktt(27);}
"bulk" {return tt.ktt(28);}
"by" {return tt.ktt(29);}
"cache" {return tt.ktt(30);}
"call" {return tt.ktt(31);}
"caller" {return tt.ktt(32);}
"cascade" {return tt.ktt(33);}
"cascaded" {return tt.ktt(34);}
"case" {return tt.ktt(35);}
"cast" {return tt.ktt(36);}
"catalog" {return tt.ktt(37);}
"catch" {return tt.ktt(38);}
"characteristics" {return tt.ktt(39);}
"character_set_catalog" {return tt.ktt(40);}
"character_set_name" {return tt.ktt(41);}
"character_set_schema" {return tt.ktt(42);}
"check" {return tt.ktt(43);}
"checkpoint" {return tt.ktt(44);}
"close" {return tt.ktt(45);}
"clustered" {return tt.ktt(46);}
"collate" {return tt.ktt(47);}
"collation" {return tt.ktt(48);}
"collation_catalog" {return tt.ktt(49);}
"collation_name" {return tt.ktt(50);}
"collation_schema" {return tt.ktt(51);}
"column" {return tt.ktt(52);}
"columns" {return tt.ktt(53);}
"columnstore" {return tt.ktt(54);}
"commit" {return tt.ktt(55);}
"committed" {return tt.ktt(56);}
"compute" {return tt.ktt(57);}
"concurrent" {return tt.ktt(58);}
"condition" {return tt.ktt(59);}
"connect" {return tt.ktt(60);}
"connection" {return tt.ktt(61);}
"constraint" {return tt.ktt(62);}
"constraints" {return tt.ktt(63);}
"continue" {return tt.ktt(64);}
"convert" {return tt.ktt(65);}
"corresponding" {return tt.ktt(66);}
"create" {return tt.ktt(67);}
"cross" {return tt.ktt(68);}
"current" {return tt.ktt(69);}
"cursor" {return tt.ktt(70);}
"cycle" {return tt.ktt(71);}
"data" {return tt.ktt(72);}
"database" {return tt.ktt(73);}
"data_compression" {return tt.ktt(74);}
"datetime_interval_code" {return tt.ktt(75);}
"datetime_interval_precision" {return tt.ktt(76);}
"day" {return tt.ktt(77);}
"dbcc" {return tt.ktt(78);}
"deallocate" {return tt.ktt(79);}
"declare" {return tt.ktt(80);}
"default" {return tt.ktt(81);}
"default_schema" {return tt.ktt(82);}
"deferrable" {return tt.ktt(83);}
"deferred" {return tt.ktt(84);}
"delay" {return tt.ktt(85);}
"delete" {return tt.ktt(86);}
"deleted" {return tt.ktt(87);}
"deny" {return tt.ktt(88);}
"desc" {return tt.ktt(89);}
"describe" {return tt.ktt(90);}
"descriptor" {return tt.ktt(91);}
"deterministic" {return tt.ktt(92);}
"diagnostics" {return tt.ktt(93);}
"disable" {return tt.ktt(94);}
"disconnect" {return tt.ktt(95);}
"disk" {return tt.ktt(96);}
"distinct" {return tt.ktt(97);}
"distributed" {return tt.ktt(98);}
"do" {return tt.ktt(99);}
"domain" {return tt.ktt(100);}
"drop" {return tt.ktt(101);}
"drop_existing" {return tt.ktt(102);}
"dump" {return tt.ktt(103);}
"each" {return tt.ktt(104);}
"elements" {return tt.ktt(105);}
"else" {return tt.ktt(106);}
"elseif" {return tt.ktt(107);}
"enable" {return tt.ktt(108);}
"encryption" {return tt.ktt(109);}
"end" {return tt.ktt(110);}
"errlvl" {return tt.ktt(111);}
"escape" {return tt.ktt(112);}
"except" {return tt.ktt(113);}
"exec" {return tt.ktt(114);}
"execute" {return tt.ktt(115);}
"exists" {return tt.ktt(116);}
"exit" {return tt.ktt(117);}
"expand" {return tt.ktt(118);}
"expansion" {return tt.ktt(119);}
"explicit" {return tt.ktt(120);}
"external" {return tt.ktt(121);}
"false" {return tt.ktt(122);}
"fast" {return tt.ktt(123);}
"fetch" {return tt.ktt(124);}
"file" {return tt.ktt(125);}
"filestream" {return tt.ktt(126);}
"filestream_on" {return tt.ktt(127);}
"fillfactor" {return tt.ktt(128);}
"first" {return tt.ktt(129);}
"following" {return tt.ktt(130);}
"for" {return tt.ktt(131);}
"force" {return tt.ktt(132);}
"forcescan" {return tt.ktt(133);}
"forceseek" {return tt.ktt(134);}
"foreign" {return tt.ktt(135);}
"from" {return tt.ktt(136);}
"full" {return tt.ktt(137);}
"function" {return tt.ktt(138);}
"get" {return tt.ktt(139);}
"global" {return tt.ktt(140);}
"go" {return tt.ktt(141);}
"goto" {return tt.ktt(142);}
"grant" {return tt.ktt(143);}
"group" {return tt.ktt(144);}
"handler" {return tt.ktt(145);}
"hash" {return tt.ktt(146);}
"having" {return tt.ktt(147);}
"high" {return tt.ktt(148);}
"hold" {return tt.ktt(149);}
"holdlock" {return tt.ktt(150);}
"hour" {return tt.ktt(151);}
"identity" {return tt.ktt(152);}
"identitycol" {return tt.ktt(153);}
"identity_insert" {return tt.ktt(154);}
"if" {return tt.ktt(155);}
"ignore_dup_key" {return tt.ktt(156);}
"immediate" {return tt.ktt(157);}
"in" {return tt.ktt(158);}
"include" {return tt.ktt(159);}
"include_null_values" {return tt.ktt(160);}
"increment" {return tt.ktt(161);}
"index" {return tt.ktt(162);}
"indicator" {return tt.ktt(163);}
"initially" {return tt.ktt(164);}
"inline" {return tt.ktt(165);}
"inner" {return tt.ktt(166);}
"inout" {return tt.ktt(167);}
"input" {return tt.ktt(168);}
"insensitive" {return tt.ktt(169);}
"insert" {return tt.ktt(170);}
"inserted" {return tt.ktt(171);}
"instead" {return tt.ktt(172);}
"intersect" {return tt.ktt(173);}
"into" {return tt.ktt(174);}
"io" {return tt.ktt(175);}
"is" {return tt.ktt(176);}
"isolation" {return tt.ktt(177);}
"iterate" {return tt.ktt(178);}
"join" {return tt.ktt(179);}
"keep" {return tt.ktt(180);}
"keepdefaults" {return tt.ktt(181);}
"keepfixed" {return tt.ktt(182);}
"keepidentity" {return tt.ktt(183);}
"key" {return tt.ktt(184);}
"kill" {return tt.ktt(185);}
"language" {return tt.ktt(186);}
"last" {return tt.ktt(187);}
"leading" {return tt.ktt(188);}
"leave" {return tt.ktt(189);}
"left" {return tt.ktt(190);}
"level" {return tt.ktt(191);}
"like" {return tt.ktt(192);}
"lineno" {return tt.ktt(193);}
"load" {return tt.ktt(194);}
"local" {return tt.ktt(195);}
"lock" {return tt.ktt(196);}
"login" {return tt.ktt(197);}
"long" {return tt.ktt(198);}
"loop" {return tt.ktt(199);}
"low" {return tt.ktt(200);}
"mark" {return tt.ktt(201);}
"match" {return tt.ktt(202);}
"matched" {return tt.ktt(203);}
"maxdop" {return tt.ktt(204);}
"maxvalue" {return tt.ktt(205);}
"member" {return tt.ktt(206);}
"merge" {return tt.ktt(207);}
"microsecond" {return tt.ktt(208);}
"minute" {return tt.ktt(209);}
"minvalue" {return tt.ktt(210);}
"mod" {return tt.ktt(211);}
"mode" {return tt.ktt(212);}
"modifies" {return tt.ktt(213);}
"month" {return tt.ktt(214);}
"name" {return tt.ktt(215);}
"names" {return tt.ktt(216);}
"national" {return tt.ktt(217);}
"native_compilation" {return tt.ktt(218);}
"natural" {return tt.ktt(219);}
"next" {return tt.ktt(220);}
"no" {return tt.ktt(221);}
"nocheck" {return tt.ktt(222);}
"noexpand" {return tt.ktt(223);}
"nolock" {return tt.ktt(224);}
"nonclustered" {return tt.ktt(225);}
"none" {return tt.ktt(226);}
"normal" {return tt.ktt(227);}
"not" {return tt.ktt(228);}
"nowait" {return tt.ktt(229);}
"null" {return tt.ktt(230);}
"nullable" {return tt.ktt(231);}
"of" {return tt.ktt(232);}
"off" {return tt.ktt(233);}
"offset" {return tt.ktt(234);}
"offsets" {return tt.ktt(235);}
"oj" {return tt.ktt(236);}
"on" {return tt.ktt(237);}
"online" {return tt.ktt(238);}
"only" {return tt.ktt(239);}
"open" {return tt.ktt(240);}
"optimize" {return tt.ktt(241);}
"option" {return tt.ktt(242);}
"optionally" {return tt.ktt(243);}
"or" {return tt.ktt(244);}
"order" {return tt.ktt(245);}
"out" {return tt.ktt(246);}
"outer" {return tt.ktt(247);}
"output" {return tt.ktt(248);}
"over" {return tt.ktt(249);}
"overlaps" {return tt.ktt(250);}
"owner" {return tt.ktt(251);}
"pad" {return tt.ktt(252);}
"pad_index" {return tt.ktt(253);}
"paglock" {return tt.ktt(254);}
"partial" {return tt.ktt(255);}
"partition" {return tt.ktt(256);}
"password" {return tt.ktt(257);}
"path" {return tt.ktt(258);}
"percent" {return tt.ktt(259);}
"persisted" {return tt.ktt(260);}
"pivot" {return tt.ktt(261);}
"plan" {return tt.ktt(262);}
"preceding" {return tt.ktt(263);}
"precision" {return tt.ktt(264);}
"prepare" {return tt.ktt(265);}
"preserve" {return tt.ktt(266);}
"prev" {return tt.ktt(267);}
"primary" {return tt.ktt(268);}
"print" {return tt.ktt(269);}
"prior" {return tt.ktt(270);}
"privileges" {return tt.ktt(271);}
"proc" {return tt.ktt(272);}
"procedure" {return tt.ktt(273);}
"profile" {return tt.ktt(274);}
"public" {return tt.ktt(275);}
"query" {return tt.ktt(276);}
"raiserror" {return tt.ktt(277);}
"range" {return tt.ktt(278);}
"raw" {return tt.ktt(279);}
"read" {return tt.ktt(280);}
"readcommitted" {return tt.ktt(281);}
"readcommittedlock" {return tt.ktt(282);}
"readonly" {return tt.ktt(283);}
"readpast" {return tt.ktt(284);}
"reads" {return tt.ktt(285);}
"readtext" {return tt.ktt(286);}
"readuncommitted" {return tt.ktt(287);}
"read_only" {return tt.ktt(288);}
"read_write" {return tt.ktt(289);}
"rebuild" {return tt.ktt(290);}
"recompile" {return tt.ktt(291);}
"reconfigure" {return tt.ktt(292);}
"references" {return tt.ktt(293);}
"relative" {return tt.ktt(294);}
"release" {return tt.ktt(295);}
"rename" {return tt.ktt(296);}
"reorganize" {return tt.ktt(297);}
"repeat" {return tt.ktt(298);}
"repeatable" {return tt.ktt(299);}
"repeatableread" {return tt.ktt(300);}
"replication" {return tt.ktt(301);}
"restart" {return tt.ktt(302);}
"restore" {return tt.ktt(303);}
"restrict" {return tt.ktt(304);}
"result" {return tt.ktt(305);}
"return" {return tt.ktt(306);}
"returned_length" {return tt.ktt(307);}
"returned_octet_length" {return tt.ktt(308);}
"returns" {return tt.ktt(309);}
"revert" {return tt.ktt(310);}
"revoke" {return tt.ktt(311);}
"right" {return tt.ktt(312);}
"role" {return tt.ktt(313);}
"rollback" {return tt.ktt(314);}
"root" {return tt.ktt(315);}
"row" {return tt.ktt(316);}
"rowcount" {return tt.ktt(317);}
"rowguidcol" {return tt.ktt(318);}
"rowlock" {return tt.ktt(319);}
"rows" {return tt.ktt(320);}
"rule" {return tt.ktt(321);}
"save" {return tt.ktt(322);}
"scale" {return tt.ktt(323);}
"schema" {return tt.ktt(324);}
"schemabinding" {return tt.ktt(325);}
"schemas" {return tt.ktt(326);}
"scroll" {return tt.ktt(327);}
"second" {return tt.ktt(328);}
"securityaudit" {return tt.ktt(329);}
"select" {return tt.ktt(330);}
"self" {return tt.ktt(331);}
"sensitive" {return tt.ktt(332);}
"separator" {return tt.ktt(333);}
"sequence" {return tt.ktt(334);}
"serializable" {return tt.ktt(335);}
"server" {return tt.ktt(336);}
"session" {return tt.ktt(337);}
"set" {return tt.ktt(338);}
"seterror" {return tt.ktt(339);}
"sets" {return tt.ktt(340);}
"setuser" {return tt.ktt(341);}
"share" {return tt.ktt(342);}
"show" {return tt.ktt(343);}
"shutdown" {return tt.ktt(344);}
"simple" {return tt.ktt(345);}
"size" {return tt.ktt(346);}
"snapshot" {return tt.ktt(347);}
"some" {return tt.ktt(348);}
"sort_in_tempdb" {return tt.ktt(349);}
"source" {return tt.ktt(350);}
"space" {return tt.ktt(351);}
"sparse" {return tt.ktt(352);}
"specific" {return tt.ktt(353);}
"sql" {return tt.ktt(354);}
"sqlexception" {return tt.ktt(355);}
"sqlstate" {return tt.ktt(356);}
"sqlwarning" {return tt.ktt(357);}
"start" {return tt.ktt(358);}
"starting" {return tt.ktt(359);}
"statistics" {return tt.ktt(360);}
"statistics_norecompute" {return tt.ktt(361);}
"synonym" {return tt.ktt(362);}
"table" {return tt.ktt(363);}
"tablesample" {return tt.ktt(364);}
"tablock" {return tt.ktt(365);}
"tablockx" {return tt.ktt(366);}
"target" {return tt.ktt(367);}
"temporary" {return tt.ktt(368);}
"textimage_on" {return tt.ktt(369);}
"textsize" {return tt.ktt(370);}
"then" {return tt.ktt(371);}
"throw" {return tt.ktt(372);}
"ties" {return tt.ktt(373);}
"timezone_hour" {return tt.ktt(374);}
"timezone_minute" {return tt.ktt(375);}
"to" {return tt.ktt(376);}
"top" {return tt.ktt(377);}
"trailing" {return tt.ktt(378);}
"tran" {return tt.ktt(379);}
"transaction" {return tt.ktt(380);}
"transfer" {return tt.ktt(381);}
"translate" {return tt.ktt(382);}
"translation" {return tt.ktt(383);}
"trigger" {return tt.ktt(384);}
"true" {return tt.ktt(385);}
"truncate" {return tt.ktt(386);}
"try" {return tt.ktt(387);}
"tsequal" {return tt.ktt(388);}
"type" {return tt.ktt(389);}
"unbounded" {return tt.ktt(390);}
"uncommitted" {return tt.ktt(391);}
"undefined" {return tt.ktt(392);}
"undo" {return tt.ktt(393);}
"union" {return tt.ktt(394);}
"unique" {return tt.ktt(395);}
"unknown" {return tt.ktt(396);}
"unnamed" {return tt.ktt(397);}
"unpivot" {return tt.ktt(398);}
"update" {return tt.ktt(399);}
"updatetext" {return tt.ktt(400);}
"updlock" {return tt.ktt(401);}
"usage" {return tt.ktt(402);}
"use" {return tt.ktt(403);}
"using" {return tt.ktt(404);}
"value" {return tt.ktt(405);}
"values" {return tt.ktt(406);}
"varcharacter" {return tt.ktt(407);}
"varying" {return tt.ktt(408);}
"view" {return tt.ktt(409);}
"views" {return tt.ktt(410);}
"waitfor" {return tt.ktt(411);}
"when" {return tt.ktt(412);}
"where" {return tt.ktt(413);}
"while" {return tt.ktt(414);}
"with" {return tt.ktt(415);}
"within" {return tt.ktt(416);}
"without" {return tt.ktt(417);}
"without_array_wrapper" {return tt.ktt(418);}
"work" {return tt.ktt(419);}
"write" {return tt.ktt(420);}
"writetext" {return tt.ktt(421);}
"xlock" {return tt.ktt(422);}
"xsinil" {return tt.ktt(423);}
"year" {return tt.ktt(424);}
"zone" {return tt.ktt(425);}
// MARKER_END_KEYWORDS


// MARKER_BEGIN_FUNCTIONS
"abs" {return tt.ftt(0);}
"acos" {return tt.ftt(1);}
"adddate" {return tt.ftt(2);}
"addtime" {return tt.ftt(3);}
"aes_decrypt" {return tt.ftt(4);}
"aes_encrypt" {return tt.ftt(5);}
"against" {return tt.ftt(6);}
"approx_count_distinct" {return tt.ftt(7);}
"app_name" {return tt.ftt(8);}
"ascii" {return tt.ftt(9);}
"asin" {return tt.ftt(10);}
"atan" {return tt.ftt(11);}
"atan2" {return tt.ftt(12);}
"avg" {return tt.ftt(13);}
"benchmark" {return tt.ftt(14);}
"bin" {return tt.ftt(15);}
"bit_and" {return tt.ftt(16);}
"bit_length" {return tt.ftt(17);}
"bit_or" {return tt.ftt(18);}
"bit_xor" {return tt.ftt(19);}
"ceil" {return tt.ftt(20);}
"ceiling" {return tt.ftt(21);}
"character_length" {return tt.ftt(22);}
"charindex" {return tt.ftt(23);}
"charset" {return tt.ftt(24);}
"char_length" {return tt.ftt(25);}
"checksum" {return tt.ftt(26);}
"choose" {return tt.ftt(27);}
"coalesce" {return tt.ftt(28);}
"coercibility" {return tt.ftt(29);}
"columnproperty" {return tt.ftt(30);}
"col_length" {return tt.ftt(31);}
"col_name" {return tt.ftt(32);}
"compress" {return tt.ftt(33);}
"concat" {return tt.ftt(34);}
"concat_ws" {return tt.ftt(35);}
"connection_id" {return tt.ftt(36);}
"contains" {return tt.ftt(37);}
"containstable" {return tt.ftt(38);}
"conv" {return tt.ftt(39);}
"convert_tz" {return tt.ftt(40);}
"cos" {return tt.ftt(41);}
"cot" {return tt.ftt(42);}
"count" {return tt.ftt(43);}
"count_big" {return tt.ftt(44);}
"crc32" {return tt.ftt(45);}
"cume_dist" {return tt.ftt(46);}
"curdate" {return tt.ftt(47);}
"current_date" {return tt.ftt(48);}
"current_time" {return tt.ftt(49);}
"current_timestamp" {return tt.ftt(50);}
"current_user" {return tt.ftt(51);}
"curtime" {return tt.ftt(52);}
"databasepropertyex" {return tt.ftt(53);}
"datalength" {return tt.ftt(54);}
"dateadd" {return tt.ftt(55);}
"datediff" {return tt.ftt(56);}
"datediff_big" {return tt.ftt(57);}
"datefromparts" {return tt.ftt(58);}
"datename" {return tt.ftt(59);}
"datepart" {return tt.ftt(60);}
"datetime2fromparts" {return tt.ftt(61);}
"datetrunc" {return tt.ftt(62);}
"date_add" {return tt.ftt(63);}
"date_format" {return tt.ftt(64);}
"date_sub" {return tt.ftt(65);}
"dayname" {return tt.ftt(66);}
"dayofmonth" {return tt.ftt(67);}
"dayofweek" {return tt.ftt(68);}
"dayofyear" {return tt.ftt(69);}
"day_hour" {return tt.ftt(70);}
"day_microsecond" {return tt.ftt(71);}
"day_minute" {return tt.ftt(72);}
"day_second" {return tt.ftt(73);}
"db_id" {return tt.ftt(74);}
"db_name" {return tt.ftt(75);}
"decode" {return tt.ftt(76);}
"decompress" {return tt.ftt(77);}
"degrees" {return tt.ftt(78);}
"dense_rank" {return tt.ftt(79);}
"des_decrypt" {return tt.ftt(80);}
"des_encrypt" {return tt.ftt(81);}
"elt" {return tt.ftt(82);}
"encode" {return tt.ftt(83);}
"encrypt" {return tt.ftt(84);}
"eomonth" {return tt.ftt(85);}
"error_line" {return tt.ftt(86);}
"error_message" {return tt.ftt(87);}
"error_number" {return tt.ftt(88);}
"error_procedure" {return tt.ftt(89);}
"error_severity" {return tt.ftt(90);}
"error_state" {return tt.ftt(91);}
"exp" {return tt.ftt(92);}
"export_set" {return tt.ftt(93);}
"extract" {return tt.ftt(94);}
"field" {return tt.ftt(95);}
"find_in_set" {return tt.ftt(96);}
"first_value" {return tt.ftt(97);}
"floor" {return tt.ftt(98);}
"fn_second_microsecond" {return tt.ftt(99);}
"format" {return tt.ftt(100);}
"formatmessage" {return tt.ftt(101);}
"found_rows" {return tt.ftt(102);}
"freetext" {return tt.ftt(103);}
"freetexttable" {return tt.ftt(104);}
"from_days" {return tt.ftt(105);}
"from_unixtime" {return tt.ftt(106);}
"getdate" {return tt.ftt(107);}
"getutcdate" {return tt.ftt(108);}
"get_format" {return tt.ftt(109);}
"get_lock" {return tt.ftt(110);}
"greatest" {return tt.ftt(111);}
"grouping" {return tt.ftt(112);}
"group_concat" {return tt.ftt(113);}
"hashbytes" {return tt.ftt(114);}
"has_perms_by_name" {return tt.ftt(115);}
"hex" {return tt.ftt(116);}
"host_name" {return tt.ftt(117);}
"hour_microsecond" {return tt.ftt(118);}
"hour_minute" {return tt.ftt(119);}
"hour_second" {return tt.ftt(120);}
"ident_current" {return tt.ftt(121);}
"ident_incr" {return tt.ftt(122);}
"ident_seed" {return tt.ftt(123);}
"ifnull" {return tt.ftt(124);}
"iif" {return tt.ftt(125);}
"inet_aton" {return tt.ftt(126);}
"inet_ntoa" {return tt.ftt(127);}
"instr" {return tt.ftt(128);}
"isdate" {return tt.ftt(129);}
"isjson" {return tt.ftt(130);}
"isnull" {return tt.ftt(131);}
"isnumeric" {return tt.ftt(132);}
"is_free_lock" {return tt.ftt(133);}
"is_member" {return tt.ftt(134);}
"is_rolemember" {return tt.ftt(135);}
"is_used_lock" {return tt.ftt(136);}
"json_array" {return tt.ftt(137);}
"json_modify" {return tt.ftt(138);}
"json_object" {return tt.ftt(139);}
"json_path_exists" {return tt.ftt(140);}
"json_query" {return tt.ftt(141);}
"json_value" {return tt.ftt(142);}
"lag" {return tt.ftt(143);}
"last_day" {return tt.ftt(144);}
"last_insert_id" {return tt.ftt(145);}
"last_value" {return tt.ftt(146);}
"lcase" {return tt.ftt(147);}
"lead" {return tt.ftt(148);}
"least" {return tt.ftt(149);}
"len" {return tt.ftt(150);}
"length" {return tt.ftt(151);}
"ln" {return tt.ftt(152);}
"load_file" {return tt.ftt(153);}
"localtime" {return tt.ftt(154);}
"localtimestamp" {return tt.ftt(155);}
"locate" {return tt.ftt(156);}
"log" {return tt.ftt(157);}
"log10" {return tt.ftt(158);}
"log2" {return tt.ftt(159);}
"lower" {return tt.ftt(160);}
"lpad" {return tt.ftt(161);}
"ltrim" {return tt.ftt(162);}
"makedate" {return tt.ftt(163);}
"maketime" {return tt.ftt(164);}
"make_set" {return tt.ftt(165);}
"master_pos_wait" {return tt.ftt(166);}
"max" {return tt.ftt(167);}
"md5" {return tt.ftt(168);}
"mid" {return tt.ftt(169);}
"min" {return tt.ftt(170);}
"minute_microsecond" {return tt.ftt(171);}
"minute_second" {return tt.ftt(172);}
"monthname" {return tt.ftt(173);}
"name_const" {return tt.ftt(174);}
"newid" {return tt.ftt(175);}
"newsequentialid" {return tt.ftt(176);}
"not_like" {return tt.ftt(177);}
"not_regexp" {return tt.ftt(178);}
"now" {return tt.ftt(179);}
"ntile" {return tt.ftt(180);}
"nullif" {return tt.ftt(181);}
"objectproperty" {return tt.ftt(182);}
"object_definition" {return tt.ftt(183);}
"object_id" {return tt.ftt(184);}
"object_name" {return tt.ftt(185);}
"object_schema_name" {return tt.ftt(186);}
"oct" {return tt.ftt(187);}
"octet_length" {return tt.ftt(188);}
"old_password" {return tt.ftt(189);}
"opendatasource" {return tt.ftt(190);}
"openquery" {return tt.ftt(191);}
"openrowset" {return tt.ftt(192);}
"openxml" {return tt.ftt(193);}
"ord" {return tt.ftt(194);}
"original_login" {return tt.ftt(195);}
"parse" {return tt.ftt(196);}
"patindex" {return tt.ftt(197);}
"percentile_cont" {return tt.ftt(198);}
"percentile_disc" {return tt.ftt(199);}
"percent_rank" {return tt.ftt(200);}
"period_add" {return tt.ftt(201);}
"period_diff" {return tt.ftt(202);}
"pi" {return tt.ftt(203);}
"position" {return tt.ftt(204);}
"pow" {return tt.ftt(205);}
"power" {return tt.ftt(206);}
"quarter" {return tt.ftt(207);}
"quote" {return tt.ftt(208);}
"quotename" {return tt.ftt(209);}
"radians" {return tt.ftt(210);}
"rand" {return tt.ftt(211);}
"rank" {return tt.ftt(212);}
"release_lock" {return tt.ftt(213);}
"replace" {return tt.ftt(214);}
"replicate" {return tt.ftt(215);}
"reverse" {return tt.ftt(216);}
"round" {return tt.ftt(217);}
"rowcount_big" {return tt.ftt(218);}
"row_count" {return tt.ftt(219);}
"row_number" {return tt.ftt(220);}
"rpad" {return tt.ftt(221);}
"rtrim" {return tt.ftt(222);}
"schema_id" {return tt.ftt(223);}
"schema_name" {return tt.ftt(224);}
"scope_identity" {return tt.ftt(225);}
"second_microsecond" {return tt.ftt(226);}
"sec_to_time" {return tt.ftt(227);}
"semantickeyphrasetable" {return tt.ftt(228);}
"semanticsimilaritydetailstable" {return tt.ftt(229);}
"semanticsimilaritytable" {return tt.ftt(230);}
"serverproperty" {return tt.ftt(231);}
"session_user" {return tt.ftt(232);}
"sha" {return tt.ftt(233);}
"sha1" {return tt.ftt(234);}
"sha2" {return tt.ftt(235);}
"sign" {return tt.ftt(236);}
"sin" {return tt.ftt(237);}
"sleep" {return tt.ftt(238);}
"soundex" {return tt.ftt(239);}
"sounds_like" {return tt.ftt(240);}
"sqrt" {return tt.ftt(241);}
"square" {return tt.ftt(242);}
"std" {return tt.ftt(243);}
"stddev" {return tt.ftt(244);}
"stddev_pop" {return tt.ftt(245);}
"stddev_samp" {return tt.ftt(246);}
"stdev" {return tt.ftt(247);}
"str" {return tt.ftt(248);}
"strcmp" {return tt.ftt(249);}
"string_agg" {return tt.ftt(250);}
"string_escape" {return tt.ftt(251);}
"str_to_date" {return tt.ftt(252);}
"stuff" {return tt.ftt(253);}
"subdate" {return tt.ftt(254);}
"substr" {return tt.ftt(255);}
"substring" {return tt.ftt(256);}
"substring_index" {return tt.ftt(257);}
"subtime" {return tt.ftt(258);}
"sum" {return tt.ftt(259);}
"suser_name" {return tt.ftt(260);}
"suser_sname" {return tt.ftt(261);}
"switchoffset" {return tt.ftt(262);}
"sysdate" {return tt.ftt(263);}
"sysdatetime" {return tt.ftt(264);}
"sysdatetimeoffset" {return tt.ftt(265);}
"system_user" {return tt.ftt(266);}
"sysutcdatetime" {return tt.ftt(267);}
"tan" {return tt.ftt(268);}
"timediff" {return tt.ftt(269);}
"timestampadd" {return tt.ftt(270);}
"timestampdiff" {return tt.ftt(271);}
"time_format" {return tt.ftt(272);}
"time_to_sec" {return tt.ftt(273);}
"todatetimeoffset" {return tt.ftt(274);}
"to_days" {return tt.ftt(275);}
"trim" {return tt.ftt(276);}
"try_cast" {return tt.ftt(277);}
"try_convert" {return tt.ftt(278);}
"try_parse" {return tt.ftt(279);}
"type_name" {return tt.ftt(280);}
"ucase" {return tt.ftt(281);}
"uncompress" {return tt.ftt(282);}
"uncompressed_length" {return tt.ftt(283);}
"unhex" {return tt.ftt(284);}
"unicode" {return tt.ftt(285);}
"unix_timestamp" {return tt.ftt(286);}
"upper" {return tt.ftt(287);}
"user" {return tt.ftt(288);}
"user_name" {return tt.ftt(289);}
"utc_date" {return tt.ftt(290);}
"utc_time" {return tt.ftt(291);}
"utc_timestamp" {return tt.ftt(292);}
"uuid" {return tt.ftt(293);}
"uuid_short" {return tt.ftt(294);}
"var" {return tt.ftt(295);}
"variance" {return tt.ftt(296);}
"var_pop" {return tt.ftt(297);}
"var_samp" {return tt.ftt(298);}
"version" {return tt.ftt(299);}
"week" {return tt.ftt(300);}
"weekday" {return tt.ftt(301);}
"weekofyear" {return tt.ftt(302);}
"weight_string" {return tt.ftt(303);}
"xact_state" {return tt.ftt(304);}
"yearweek" {return tt.ftt(305);}
"year_month" {return tt.ftt(306);}
// MARKER_END_FUNCTIONS


// MARKER_BEGIN_PARAMETERS
"ansi_defaults" {return tt.ptt(0);}
"ansi_nulls" {return tt.ptt(1);}
"ansi_null_dflt_off" {return tt.ptt(2);}
"ansi_null_dflt_on" {return tt.ptt(3);}
"ansi_padding" {return tt.ptt(4);}
"ansi_warnings" {return tt.ptt(5);}
"arithabort" {return tt.ptt(6);}
"arithignore" {return tt.ptt(7);}
"concat_null_yields_null" {return tt.ptt(8);}
"context_info" {return tt.ptt(9);}
"cursor_close_on_commit" {return tt.ptt(10);}
"datefirst" {return tt.ptt(11);}
"dateformat" {return tt.ptt(12);}
"deadlock_priority" {return tt.ptt(13);}
"fmtonly" {return tt.ptt(14);}
"forceplan" {return tt.ptt(15);}
"implicit_transactions" {return tt.ptt(16);}
"lock_timeout" {return tt.ptt(17);}
"nocount" {return tt.ptt(18);}
"noexec" {return tt.ptt(19);}
"numeric_roundabort" {return tt.ptt(20);}
"parseonly" {return tt.ptt(21);}
"query_governor_cost_limit" {return tt.ptt(22);}
"quoted_identifier" {return tt.ptt(23);}
"remote_proc_transactions" {return tt.ptt(24);}
"showplan_all" {return tt.ptt(25);}
"showplan_text" {return tt.ptt(26);}
"showplan_xml" {return tt.ptt(27);}
"xact_abort" {return tt.ptt(28);}
// MARKER_END_PARAMETERS


// MARKER_BEGIN_EXCEPTIONS
// MARKER_END_EXCEPTIONS

{IDENTIFIER}           { return stt.identifier; }
{QUOTED_IDENTIFIER}    { return stt.identifier; }
.                      { return stt.identifier; }

