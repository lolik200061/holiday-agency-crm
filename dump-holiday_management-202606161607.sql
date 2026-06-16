--
-- PostgreSQL database dump
--

-- Dumped from database version 17.0
-- Dumped by pg_dump version 17.0

-- Started on 2026-06-16 16:07:40

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- TOC entry 232 (class 1255 OID 17248)
-- Name: check_is_employee(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.check_is_employee() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
BEGIN
    -- Проверяем, что роль пользователя соответствует 'сотрудник' или 'администратор'
    IF (SELECT name FROM roles WHERE id = (SELECT role_id FROM users WHERE id = NEW.employee_id)) 
       NOT IN ('сотрудник', 'администратор') THEN
        RAISE EXCEPTION 'Назначенный пользователь не является сотрудником или администратором!';
    END IF;
    RETURN NEW;
END;
$$;


ALTER FUNCTION public.check_is_employee() OWNER TO postgres;

--
-- TOC entry 233 (class 1255 OID 17249)
-- Name: check_staff_overlap(); Type: FUNCTION; Schema: public; Owner: postgres
--

CREATE FUNCTION public.check_staff_overlap() RETURNS trigger
    LANGUAGE plpgsql
    AS $$
DECLARE
    new_start TIMESTAMP;
    new_end TIMESTAMP;
    has_overlap BOOLEAN;
BEGIN
    -- Получаем время начала и рассчитываем конец нового мероприятия
    SELECT o.event_datetime, (o.event_datetime + (e.duration_minutes || ' minutes')::interval)
    INTO new_start, new_end
    FROM orders o JOIN events e ON o.event_id = e.id
    WHERE o.id = NEW.order_id;

    -- Ищем пересечения с уже назначенными заказами этого сотрудника
    SELECT EXISTS (
        SELECT 1 FROM order_staff os
        JOIN orders o2 ON os.order_id = o2.id
        JOIN events e2 ON o2.event_id = e2.id
        WHERE os.employee_id = NEW.employee_id
        AND NEW.order_id != os.order_id
        AND (new_start, new_end) OVERLAPS (o2.event_datetime, o2.event_datetime + (e2.duration_minutes || ' minutes')::interval)
    ) INTO has_overlap;

    IF has_overlap THEN
        RAISE EXCEPTION 'Сотрудник ID % уже занят на другом мероприятии в период с %', NEW.employee_id, new_start;
    END IF;
    RETURN NEW;
END;
$$;


ALTER FUNCTION public.check_staff_overlap() OWNER TO postgres;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- TOC entry 217 (class 1259 OID 17250)
-- Name: employee_details; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.employee_details (
    id integer NOT NULL,
    user_id integer,
    "position" character varying(100),
    inn character varying(12),
    passport_data text NOT NULL,
    CONSTRAINT check_inn_length CHECK (((inn)::text ~ '^[0-9]{12}$'::text))
);


ALTER TABLE public.employee_details OWNER TO postgres;

--
-- TOC entry 218 (class 1259 OID 17256)
-- Name: employee_details_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.employee_details_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.employee_details_id_seq OWNER TO postgres;

--
-- TOC entry 4897 (class 0 OID 0)
-- Dependencies: 218
-- Name: employee_details_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.employee_details_id_seq OWNED BY public.employee_details.id;


--
-- TOC entry 219 (class 1259 OID 17257)
-- Name: events; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.events (
    id integer NOT NULL,
    title character varying(255) NOT NULL,
    duration_minutes integer NOT NULL,
    price numeric(10,2) NOT NULL,
    description text,
    photo_path text,
    age_limit character varying(10) NOT NULL
);


ALTER TABLE public.events OWNER TO postgres;

--
-- TOC entry 220 (class 1259 OID 17262)
-- Name: events_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.events_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.events_id_seq OWNER TO postgres;

--
-- TOC entry 4898 (class 0 OID 0)
-- Dependencies: 220
-- Name: events_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.events_id_seq OWNED BY public.events.id;


--
-- TOC entry 221 (class 1259 OID 17263)
-- Name: feedback; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.feedback (
    id integer NOT NULL,
    client_id integer,
    message_text text NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    is_processed boolean DEFAULT false,
    admin_response text
);


ALTER TABLE public.feedback OWNER TO postgres;

--
-- TOC entry 222 (class 1259 OID 17270)
-- Name: feedback_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.feedback_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.feedback_id_seq OWNER TO postgres;

--
-- TOC entry 4899 (class 0 OID 0)
-- Dependencies: 222
-- Name: feedback_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.feedback_id_seq OWNED BY public.feedback.id;


--
-- TOC entry 223 (class 1259 OID 17271)
-- Name: order_staff; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.order_staff (
    id integer NOT NULL,
    order_id integer,
    employee_id integer,
    staff_role character varying(100)
);


ALTER TABLE public.order_staff OWNER TO postgres;

--
-- TOC entry 224 (class 1259 OID 17274)
-- Name: order_staff_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.order_staff_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.order_staff_id_seq OWNER TO postgres;

--
-- TOC entry 4900 (class 0 OID 0)
-- Dependencies: 224
-- Name: order_staff_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.order_staff_id_seq OWNED BY public.order_staff.id;


--
-- TOC entry 225 (class 1259 OID 17275)
-- Name: orders; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.orders (
    id integer NOT NULL,
    client_id integer,
    event_id integer,
    order_date timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    event_datetime timestamp without time zone NOT NULL,
    participants_count integer NOT NULL,
    status character varying(50) DEFAULT 'новый'::character varying,
    CONSTRAINT check_event_date CHECK ((event_datetime > order_date)),
    CONSTRAINT check_participants CHECK ((participants_count > 0)),
    CONSTRAINT orders_participants_count_check CHECK ((participants_count > 0))
);


ALTER TABLE public.orders OWNER TO postgres;

--
-- TOC entry 226 (class 1259 OID 17283)
-- Name: orders_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.orders_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.orders_id_seq OWNER TO postgres;

--
-- TOC entry 4901 (class 0 OID 0)
-- Dependencies: 226
-- Name: orders_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.orders_id_seq OWNED BY public.orders.id;


--
-- TOC entry 227 (class 1259 OID 17284)
-- Name: roles; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.roles (
    id integer NOT NULL,
    name character varying(50) NOT NULL
);


ALTER TABLE public.roles OWNER TO postgres;

--
-- TOC entry 228 (class 1259 OID 17287)
-- Name: roles_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.roles_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.roles_id_seq OWNER TO postgres;

--
-- TOC entry 4902 (class 0 OID 0)
-- Dependencies: 228
-- Name: roles_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.roles_id_seq OWNED BY public.roles.id;


--
-- TOC entry 229 (class 1259 OID 17288)
-- Name: users; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.users (
    id integer NOT NULL,
    full_name character varying(255) NOT NULL,
    phone character varying(20) NOT NULL,
    email character varying(100) NOT NULL,
    login character varying(50) NOT NULL,
    password_hash text NOT NULL,
    role_id integer,
    is_blocked boolean DEFAULT false,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    reset_token character varying(255),
    reset_expires timestamp without time zone,
    CONSTRAINT check_email_format CHECK (((email)::text ~* '^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$'::text)),
    CONSTRAINT check_phone_format CHECK (((phone)::text ~* '^\+?[0-9]{10,15}$'::text))
);


ALTER TABLE public.users OWNER TO postgres;

--
-- TOC entry 230 (class 1259 OID 17297)
-- Name: users_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.users_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.users_id_seq OWNER TO postgres;

--
-- TOC entry 4903 (class 0 OID 0)
-- Dependencies: 230
-- Name: users_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.users_id_seq OWNED BY public.users.id;


--
-- TOC entry 231 (class 1259 OID 17298)
-- Name: view_revenue_report; Type: VIEW; Schema: public; Owner: postgres
--

CREATE VIEW public.view_revenue_report AS
 SELECT e.title,
    count(o.id) AS total_orders,
    sum(e.price) AS total_income
   FROM (public.orders o
     JOIN public.events e ON ((o.event_id = e.id)))
  WHERE ((o.status)::text = 'проведён'::text)
  GROUP BY e.title;


ALTER VIEW public.view_revenue_report OWNER TO postgres;

--
-- TOC entry 4677 (class 2604 OID 17303)
-- Name: employee_details id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.employee_details ALTER COLUMN id SET DEFAULT nextval('public.employee_details_id_seq'::regclass);


--
-- TOC entry 4678 (class 2604 OID 17304)
-- Name: events id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.events ALTER COLUMN id SET DEFAULT nextval('public.events_id_seq'::regclass);


--
-- TOC entry 4679 (class 2604 OID 17305)
-- Name: feedback id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.feedback ALTER COLUMN id SET DEFAULT nextval('public.feedback_id_seq'::regclass);


--
-- TOC entry 4682 (class 2604 OID 17306)
-- Name: order_staff id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_staff ALTER COLUMN id SET DEFAULT nextval('public.order_staff_id_seq'::regclass);


--
-- TOC entry 4683 (class 2604 OID 17307)
-- Name: orders id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders ALTER COLUMN id SET DEFAULT nextval('public.orders_id_seq'::regclass);


--
-- TOC entry 4686 (class 2604 OID 17308)
-- Name: roles id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.roles ALTER COLUMN id SET DEFAULT nextval('public.roles_id_seq'::regclass);


--
-- TOC entry 4687 (class 2604 OID 17309)
-- Name: users id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users ALTER COLUMN id SET DEFAULT nextval('public.users_id_seq'::regclass);


--
-- TOC entry 4878 (class 0 OID 17250)
-- Dependencies: 217
-- Data for Name: employee_details; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.employee_details (id, user_id, "position", inn, passport_data) FROM stdin;
9	6	Технический специалист	123456789033	4515 000111 выдан УВД 12.02.2016
12	9	DJ / Звукорежиссер	123456789066	4518 000444 выдан УВД 25.05.2019
4	4	Аниматор	987654321098	4512 654321 выдан УВД г. Москвы 20.05.2020
10	7	Аниматор	123456789232	4516 000222 выдан УВД 15.03.2017
13	25	DJ	111111111111	2324098765
3	3	Ведущий мероприятий	123456789012	4510 123456 выдан УВД г. Москвы 10.01.2015
11	8	Ведущий	123456789055	4517 000333 выдан УВД 20.04.2010
\.


--
-- TOC entry 4880 (class 0 OID 17257)
-- Dependencies: 219
-- Data for Name: events; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.events (id, title, duration_minutes, price, description, photo_path, age_limit) FROM stdin;
1	Тесла-шоу: Молнии	50	14000.00	Безопасное шоу с настоящими молниями и музыкой.	tesla.jpg	6+
3	Кулинарный баттл: Десерты	180	22000.00	Соревнование по приготовлению авторских десертов с шеф-поваром.	cook.jpg	12+
2	VR-Турнир	120	18000.00	Соревнования в виртуальной реальности на профессиональном оборудовании. А также возможность поиграть в игры виртуальной реальности!	1772467623868_vr.jpg	10+
5	Пенная дискотека	60	20000.00	Огромное количество пены и зажигательная музыка под открытым небом.	foam.jpg	0+
6	Мафия: Профессионалы	120	7000.00	Психологическая игра с профессиональным ведущим и реквизитом.	mafia.jpg	16+
7	Пиратская вечеринка	120	15000.00	Веселое приключение для детей с поиском клада.	pirates.jpg	6+
8	Научное шоу	60	12000.00	Захватывающие химические и физические опыты.	science.jpg	0+
10	Мастер-класс по пицце	150	8000.00	Учимся готовить настоящую итальянскую пиццу.	pizza.jpg	12+
11	Крио-шоу с мороженым	45	10000.00	Шоу с жидким азотом и дегустацией.	cryo.jpg	6+
4	Детективное агентство	90	13500.00	Квест-расследование с поиском улик и допросом подозреваемых.	detective.jpg	6+
9	Ночной хоррор-квест	90	25000.00	Страшный квест для любителей адреналина.	horror.jpg	18+
12	Путешествие в космос	30	5000.00	лялляляляляля	mafia.jpg	6+
\.


--
-- TOC entry 4882 (class 0 OID 17263)
-- Dependencies: 221
-- Data for Name: feedback; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.feedback (id, client_id, message_text, created_at, is_processed, admin_response) FROM stdin;
1	1	Здравствуйте! Можно ли заказать мероприятие на 25 человек?	2026-02-27 14:09:45.646729	t	Здравствуйте, конечно! ждем вас по адресу г.Нижний Новгород, пл.Комсомольская,д.5б, в любое удобное для вас время!
2	2	Спасибо за праздник! Все было очень круто!	2026-02-27 14:09:45.646729	t	спасибо большое, ждем вас снова!
3	17	можно ли заказать мастер класс на 30-ть человек?	2026-03-14 13:29:17.335012	f	\N
4	24	Можно ли заказать у вас корпоратив на 100 человек?	2026-03-18 13:59:55.169513	t	Здравствуйте! для такого заказа нужно созвониться с менеджером укажитие время когда вам удобно?
5	24	Здравствуйте, можете ли корпоратив на 50 человек ?	2026-06-09 14:26:47.587677	t	здравствуйте да ! \n
\.


--
-- TOC entry 4884 (class 0 OID 17271)
-- Dependencies: 223
-- Data for Name: order_staff; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.order_staff (id, order_id, employee_id, staff_role) FROM stdin;
1	1	3	Ведущий
2	2	4	Аниматор
4	5	3	Ведущий
5	7	3	Ведущий
6	9	3	Ведущий
7	5	9	Звук
8	9	9	Звук
9	6	7	Аниматор
10	10	7	Аниматор
12	13	8	Ведущий
14	15	8	Ведущий
16	3	4	Аниматор
17	12	8	Ведущий
18	8	8	Ведущий
19	11	4	Аниматор
22	16	7	Аниматор
23	13	9	DJ / Звукорежиссер
26	4	8	Ведущий
27	14	8	Ведущий
28	15	9	DJ / Звукорежиссер
29	19	7	Аниматор
30	18	9	DJ / Звукорежиссер
31	18	8	Ведущий
35	21	6	Технический специалист
44	29	4	Аниматор
45	36	8	Ведущий
46	36	9	DJ / Звукорежиссер
\.


--
-- TOC entry 4886 (class 0 OID 17275)
-- Dependencies: 225
-- Data for Name: orders; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.orders (id, client_id, event_id, order_date, event_datetime, participants_count, status) FROM stdin;
1	1	1	2026-02-01 10:00:00	2026-02-15 14:00:00	10	проведён
2	2	2	2026-02-05 12:00:00	2026-02-20 11:00:00	15	проведён
5	1	1	2026-01-05 00:00:00	2026-01-10 12:00:00	12	проведён
6	2	6	2026-01-08 00:00:00	2026-01-15 18:00:00	10	проведён
7	1	2	2026-01-12 00:00:00	2026-01-20 15:00:00	8	проведён
8	2	8	2026-01-15 00:00:00	2026-01-25 19:00:00	20	проведён
9	1	5	2026-02-01 00:00:00	2026-02-10 14:00:00	15	проведён
10	2	7	2026-02-05 00:00:00	2026-02-14 10:00:00	6	проведён
11	1	10	2026-02-10 00:00:00	2026-02-22 17:00:00	12	проведён
3	1	4	2026-02-20 09:00:00	2026-03-01 15:00:00	10	проведён
16	2	4	2026-02-27 16:47:00.335551	2026-02-28 20:00:00	10	проведён
12	2	1	2026-02-15 00:00:00	2026-02-27 15:00:00	10	проведён
4	2	3	2026-02-25 18:00:00	2026-03-05 21:00:00	5	проведён
13	1	3	2026-02-20 00:00:00	2026-03-05 18:00:00	10	проведён
14	2	9	2026-02-21 00:00:00	2026-03-08 12:00:00	15	проведён
15	1	4	2026-02-22 00:00:00	2026-03-13 17:00:00	10	проведён
20	17	6	2026-03-14 13:01:32.526823	2026-03-25 17:05:00	2	отменён
18	17	6	2026-03-13 21:18:09.213454	2026-03-18 15:00:00	10	проведён
19	17	10	2026-03-13 21:21:03.079842	2026-04-18 12:20:00	15	проведён
21	24	6	2026-03-18 13:35:30.647363	2026-03-28 20:00:00	13	проведён
23	24	1	2026-05-17 15:21:29.632376	2026-05-20 15:30:00	10	проведён
24	24	6	2026-05-17 15:21:46.338675	2026-05-29 15:17:00	15	проведён
28	24	1	2026-05-19 14:03:24.492751	2026-06-14 12:00:00	10	отменён
30	24	6	2026-06-09 14:29:04.521302	2026-06-18 20:31:00	16	Отменён
31	24	6	2026-06-15 20:40:41.078816	2026-06-19 23:43:00	20	Новый
33	26	6	2026-06-15 20:45:22.120547	2026-06-28 08:55:00	55	Новый
35	27	8	2026-06-15 21:19:07.674147	2026-07-24 09:10:00	50	Новый
36	27	5	2026-06-15 21:23:32.252068	2026-06-17 10:30:00	10	Новый
29	1	4	2026-06-07 18:20:53.956461	2026-06-14 12:34:00	1	проведён
\.


--
-- TOC entry 4888 (class 0 OID 17284)
-- Dependencies: 227
-- Data for Name: roles; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.roles (id, name) FROM stdin;
1	клиент
2	сотрудник
3	администратор
\.


--
-- TOC entry 4890 (class 0 OID 17288)
-- Dependencies: 229
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: postgres
--

COPY public.users (id, full_name, phone, email, login, password_hash, role_id, is_blocked, created_at, reset_token, reset_expires) FROM stdin;
15	Иванов Иван Сергеевич	+79991239123	dsjfskfj@mail.ru	client3	$2a$10$bWc1tGgBHfNhCFyYIEe.kefTZxw1x0vAe7pFCVmbVIIAPXv8pCHFW	1	f	2026-03-02 11:12:40.032623	\N	\N
1	Иванов Иван Петрович	+79001112235	ivanov@mail.ru	client1	$2y$10$.YjQdRazjQ.IbhMeDb5/..lNWu9l9FdZt7/NL1rgidoQQwCsVPqOy	1	f	2026-02-27 14:06:32.303697	\N	\N
5	Смирнов Дмитрий Олегович	+79998887766	admin@holiday.ru	admin	$2a$10$a6t5bMfWhCVJ9MuqtbmCHeaw7oHDkDTSlXlWYsRbaPuJPERsAI8BS	3	f	2026-02-27 14:06:32.303697	\N	\N
7	Морозова Ольга Викторовна	+77324727381	morozova@holiday.ru	staff4	$2a$10$Pvgh16X6jniGdes37cFbOeGtthjt4CjhfV2lFSIWLEu.yOC9aN16e	2	f	2026-02-27 14:09:58.393421	\N	\N
4	Кузнецова Елена Игоревна	+79223334455	kuznecova_work@mail.ru	staff2	$2a$10$Wt7pshmM2l4iCQMGLwhwBuleFO3PnHCCgUgRKpgpyr.v4gZbl/RsW	2	f	2026-02-27 14:06:32.303697	\N	\N
9	Павлова Мария Львовна	+79001110004	pavlova@holiday.ru	staff6	$2a$10$nEnsJKWar5q/.AGUZIhCd.hPllEvfZRYOzATKs.ivprRhIBiqfXgC	2	f	2026-02-27 14:09:58.393421	\N	\N
6	Васильев Игорь Петрович	+79001110001	vasiliev@holiday.ru	staff3	$2a$10$c13Yv.LYaa8rlXVvRxGOluhhakb5ZAdOJMsfdo9TIh0qUAj.D61JG	2	f	2026-02-27 14:09:58.393421	\N	\N
23	Иванов Иван Петрович	+79049043399	lok@mail.ru	c4	$2a$10$a6t5bMfWhCVJ9MuqtbmCHeaw7oHDkDTSlXlWYsRbaPuJPERsAI8BS	1	f	2026-03-18 13:33:10.302518	\N	\N
24	Вихрев Василий Евгеньевич	79049043399	pchelkina.rin@yandex.ru	lok	$2y$10$SLUHyuGpjvFm8q0UtR1KOOFRi0a2T.9ULlmkNgn6UoQpQUFBV7cAK	1	f	2026-03-18 13:34:16.176924	\N	\N
17	Васильев Вася Викторович	+79091236644	123@mail.ru	c2	$2y$10$/3zDFYN0AQvYWScLH/2Z.unow.gZJhFU7KeIppM5r/tQrD8zNmSFq	1	f	2026-03-13 20:50:32.155476	\N	\N
2	Петрова Анна Александровна	+79004445511	arin.sunsun.mail.com@mail.ru	client2	$2y$10$4drezAJP6SQPHyuiqopVuuKRpgO9isXM1xT2lKMdP1NsRdlsLwc3W	1	f	2026-02-27 14:06:32.303697	4adced1900cf66ce9563ca3a6d10271f6bccfb1901f8da2891fa1e953f63f8f6	2026-05-20 00:09:29
25	kdskkdskfk	+72313123123	sdfsdf@mail.ru	lolik	$2a$10$as/yEI9HDjqSoTahCwkcpOfY/CRrgs2DQ.bYsNAp.3eURFQXdzetG	2	f	2026-03-18 14:07:45.709284	\N	\N
3	Сидоров Алексей Петрович	+79110001122	sidorov_work@mail.ru	staff1	$2a$10$qQ71Pcp8xOxihbSDycjDfOR9Qh8O9KI94gnFzBiOxHZRw3HgxZK3u	2	f	2026-02-27 14:06:32.303697	\N	\N
26	Жукова Арина Сергеевна	+77324727383	parfenovich95@yandex.ru	polik	$2y$10$178XG5.0EIdtd69DXIK0ZOdC5DgFPTmDaCaI/ehSrz.d3tYQv2p5a	1	f	2026-06-15 20:44:41.707621	\N	\N
27	Мухин Артем Валерьевич	+72131313123	lfkf@mail.ru	kik	$2y$10$T5sIdcfPAim45FXXaGIwj.LcGLlM80joG4/HOHhLtswE4CCs46Q5S	1	f	2026-06-15 21:16:15.686139	\N	\N
8	Белов Артем Денисович	+79001110003	belov@holiday.ru	staff5	$2a$10$K/Ws5j2ahKrXcRxtnBdo6.k2IDfP27tZbOPZBL8evisUP11yjRg5S	2	f	2026-02-27 14:09:58.393421	\N	\N
\.


--
-- TOC entry 4904 (class 0 OID 0)
-- Dependencies: 218
-- Name: employee_details_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.employee_details_id_seq', 13, true);


--
-- TOC entry 4905 (class 0 OID 0)
-- Dependencies: 220
-- Name: events_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.events_id_seq', 12, true);


--
-- TOC entry 4906 (class 0 OID 0)
-- Dependencies: 222
-- Name: feedback_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.feedback_id_seq', 5, true);


--
-- TOC entry 4907 (class 0 OID 0)
-- Dependencies: 224
-- Name: order_staff_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.order_staff_id_seq', 46, true);


--
-- TOC entry 4908 (class 0 OID 0)
-- Dependencies: 226
-- Name: orders_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.orders_id_seq', 36, true);


--
-- TOC entry 4909 (class 0 OID 0)
-- Dependencies: 228
-- Name: roles_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.roles_id_seq', 3, true);


--
-- TOC entry 4910 (class 0 OID 0)
-- Dependencies: 230
-- Name: users_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.users_id_seq', 27, true);


--
-- TOC entry 4697 (class 2606 OID 17311)
-- Name: employee_details employee_details_inn_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.employee_details
    ADD CONSTRAINT employee_details_inn_key UNIQUE (inn);


--
-- TOC entry 4699 (class 2606 OID 17313)
-- Name: employee_details employee_details_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.employee_details
    ADD CONSTRAINT employee_details_pkey PRIMARY KEY (id);


--
-- TOC entry 4701 (class 2606 OID 17315)
-- Name: employee_details employee_details_user_id_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.employee_details
    ADD CONSTRAINT employee_details_user_id_key UNIQUE (user_id);


--
-- TOC entry 4703 (class 2606 OID 17317)
-- Name: events events_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.events
    ADD CONSTRAINT events_pkey PRIMARY KEY (id);


--
-- TOC entry 4706 (class 2606 OID 17319)
-- Name: feedback feedback_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.feedback
    ADD CONSTRAINT feedback_pkey PRIMARY KEY (id);


--
-- TOC entry 4708 (class 2606 OID 17321)
-- Name: order_staff order_staff_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_staff
    ADD CONSTRAINT order_staff_pkey PRIMARY KEY (id);


--
-- TOC entry 4711 (class 2606 OID 17323)
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);


--
-- TOC entry 4713 (class 2606 OID 17325)
-- Name: roles roles_name_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.roles
    ADD CONSTRAINT roles_name_key UNIQUE (name);


--
-- TOC entry 4715 (class 2606 OID 17327)
-- Name: roles roles_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.roles
    ADD CONSTRAINT roles_pkey PRIMARY KEY (id);


--
-- TOC entry 4718 (class 2606 OID 17329)
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- TOC entry 4720 (class 2606 OID 17331)
-- Name: users users_login_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_login_key UNIQUE (login);


--
-- TOC entry 4722 (class 2606 OID 17333)
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- TOC entry 4704 (class 1259 OID 17334)
-- Name: idx_events_filter; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_events_filter ON public.events USING btree (age_limit, price);


--
-- TOC entry 4709 (class 1259 OID 17335)
-- Name: idx_orders_date; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_orders_date ON public.orders USING btree (event_datetime);


--
-- TOC entry 4716 (class 1259 OID 17336)
-- Name: idx_users_login; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_users_login ON public.users USING btree (login);


--
-- TOC entry 4730 (class 2620 OID 17337)
-- Name: order_staff trg_check_employee_role; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trg_check_employee_role BEFORE INSERT OR UPDATE ON public.order_staff FOR EACH ROW EXECUTE FUNCTION public.check_is_employee();


--
-- TOC entry 4731 (class 2620 OID 17338)
-- Name: order_staff trg_staff_schedule_overlap; Type: TRIGGER; Schema: public; Owner: postgres
--

CREATE TRIGGER trg_staff_schedule_overlap BEFORE INSERT OR UPDATE ON public.order_staff FOR EACH ROW EXECUTE FUNCTION public.check_staff_overlap();


--
-- TOC entry 4723 (class 2606 OID 17339)
-- Name: employee_details employee_details_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.employee_details
    ADD CONSTRAINT employee_details_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id) ON DELETE CASCADE;


--
-- TOC entry 4724 (class 2606 OID 17344)
-- Name: feedback feedback_client_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.feedback
    ADD CONSTRAINT feedback_client_id_fkey FOREIGN KEY (client_id) REFERENCES public.users(id);


--
-- TOC entry 4725 (class 2606 OID 17349)
-- Name: order_staff order_staff_employee_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_staff
    ADD CONSTRAINT order_staff_employee_id_fkey FOREIGN KEY (employee_id) REFERENCES public.users(id);


--
-- TOC entry 4726 (class 2606 OID 17354)
-- Name: order_staff order_staff_order_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_staff
    ADD CONSTRAINT order_staff_order_id_fkey FOREIGN KEY (order_id) REFERENCES public.orders(id) ON DELETE CASCADE;


--
-- TOC entry 4727 (class 2606 OID 17359)
-- Name: orders orders_client_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_client_id_fkey FOREIGN KEY (client_id) REFERENCES public.users(id);


--
-- TOC entry 4728 (class 2606 OID 17364)
-- Name: orders orders_event_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_event_id_fkey FOREIGN KEY (event_id) REFERENCES public.events(id);


--
-- TOC entry 4729 (class 2606 OID 17369)
-- Name: users users_role_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_role_id_fkey FOREIGN KEY (role_id) REFERENCES public.roles(id) ON DELETE RESTRICT;


-- Completed on 2026-06-16 16:07:41

--
-- PostgreSQL database dump complete
--

