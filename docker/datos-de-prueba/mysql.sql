-- MySQL dump 10.13  Distrib 8.4.11, for Linux (aarch64)
--
-- Host: localhost    Database: donaciones_service
-- ------------------------------------------------------
-- Server version	8.4.11

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `donaciones_service`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `donaciones_service` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `donaciones_service`;

--
-- Table structure for table `algoritmoAsignacion`
--

DROP TABLE IF EXISTS `algoritmoAsignacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `algoritmoAsignacion` (
  `tipo` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `factorSuavizado` double DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `algoritmoAsignacion_chk_1` CHECK ((`tipo` in (_utf8mb4'COMPATIBILIDAD_SEMANTICA',_utf8mb4'PRIORIDAD_SUBATENDIDOS'))),
  CONSTRAINT `algoritmoAsignacion_chk_2` CHECK ((`tipo` in (_utf8mb4'PRIORIDAD_SUBATENDIDOS',_utf8mb4'COMPATIBILIDAD_SEMANTICA')))
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `algoritmoAsignacion`
--

LOCK TABLES `algoritmoAsignacion` WRITE;
/*!40000 ALTER TABLE `algoritmoAsignacion` DISABLE KEYS */;
INSERT INTO `algoritmoAsignacion` VALUES ('COMPATIBILIDAD_SEMANTICA',1,NULL),('PRIORIDAD_SUBATENDIDOS',2,0.1);
/*!40000 ALTER TABLE `algoritmoAsignacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `asignacion`
--

DROP TABLE IF EXISTS `asignacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `asignacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidadAsignada` double NOT NULL,
  `fechaDeAsignacion` datetime(6) NOT NULL,
  `donacion_id` bigint NOT NULL,
  `necesidad_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKl3lydu4f1rcygstrds0qxl411` (`donacion_id`),
  KEY `FKl2u7rihf7343scaty6nbgljuh` (`necesidad_id`),
  CONSTRAINT `FKhha68ctdvbolqn8bbuqblsgiw` FOREIGN KEY (`donacion_id`) REFERENCES `donacion` (`id`),
  CONSTRAINT `FKl2u7rihf7343scaty6nbgljuh` FOREIGN KEY (`necesidad_id`) REFERENCES `necesidad` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `asignacion`
--

LOCK TABLES `asignacion` WRITE;
/*!40000 ALTER TABLE `asignacion` DISABLE KEYS */;
INSERT INTO `asignacion` VALUES (1,50,'2026-10-10 02:04:31.309661',1,1),(2,12,'2026-10-10 02:04:31.332063',2,2),(3,40,'2026-10-10 02:04:31.350823',3,3),(4,80,'2026-10-10 02:04:31.368938',4,5),(5,20,'2026-10-10 13:06:52.659380',7,3);
/*!40000 ALTER TABLE `asignacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bien`
--

DROP TABLE IF EXISTS `bien`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bien` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `subcategoria_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKhi6fdel3jqv2up020tp9dolsk` (`subcategoria_id`),
  CONSTRAINT `FKhi6fdel3jqv2up020tp9dolsk` FOREIGN KEY (`subcategoria_id`) REFERENCES `subcategoria` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bien`
--

LOCK TABLES `bien` WRITE;
/*!40000 ALTER TABLE `bien` DISABLE KEYS */;
INSERT INTO `bien` VALUES (1,'Bien de categoría Alimentos',1),(2,'Bien de categoría Mobiliario',8),(3,'Bien de categoría Alimentos',4),(4,'Bien de categoría Educación',15),(5,'Bien de categoría Vestimenta',12),(6,'Bien de categoría Alimentos',2),(7,'Bien de categoría Mobiliario',9),(8,'Bien de categoría Higiene personal',17);
/*!40000 ALTER TABLE `bien` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bienDonado`
--

DROP TABLE IF EXISTS `bienDonado`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bienDonado` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` double NOT NULL,
  `estadoFisico` enum('NUEVO','USADO') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fechaVencimiento` date DEFAULT NULL,
  `foto` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `unidad` enum('GRAMOS','KILOGRAMOS','LITROS','UNIDADES') COLLATE utf8mb4_unicode_ci NOT NULL,
  `bien_id` bigint NOT NULL,
  `cargaDonacion_id` bigint DEFAULT NULL,
  `donacion_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKb4ao5si8srt7y3ej90hcrud1s` (`bien_id`),
  KEY `FK1sctihq7ltbfrayh7qnxcgda9` (`cargaDonacion_id`),
  KEY `FKaee59qmmexqjdoecwmrpg2u5b` (`donacion_id`),
  CONSTRAINT `FK1sctihq7ltbfrayh7qnxcgda9` FOREIGN KEY (`cargaDonacion_id`) REFERENCES `cargaDonacion` (`id`),
  CONSTRAINT `FKaee59qmmexqjdoecwmrpg2u5b` FOREIGN KEY (`donacion_id`) REFERENCES `donacion` (`id`),
  CONSTRAINT `FKb4ao5si8srt7y3ej90hcrud1s` FOREIGN KEY (`bien_id`) REFERENCES `bien` (`id`),
  CONSTRAINT `bienDonado_chk_1` CHECK ((`unidad` in (_utf8mb4'KILOGRAMOS',_utf8mb4'GRAMOS',_utf8mb4'LITROS',_utf8mb4'UNIDADES'))),
  CONSTRAINT `bienDonado_chk_2` CHECK (((`estadoFisico` is null) or (`estadoFisico` in (_utf8mb4'USADO',_utf8mb4'NUEVO'))))
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bienDonado`
--

LOCK TABLES `bienDonado` WRITE;
/*!40000 ALTER TABLE `bienDonado` DISABLE KEYS */;
INSERT INTO `bienDonado` VALUES (1,50,NULL,'2027-04-09',NULL,'KILOGRAMOS',1,1,1),(2,12,'USADO',NULL,NULL,'UNIDADES',2,2,2),(3,40,NULL,'2027-01-09',NULL,'LITROS',3,3,3),(4,80,'NUEVO',NULL,NULL,'UNIDADES',4,4,4),(5,15,'NUEVO',NULL,NULL,'UNIDADES',5,5,5),(6,100,NULL,'2027-06-09',NULL,'KILOGRAMOS',6,6,6),(7,20,NULL,'2027-01-10',NULL,'LITROS',3,7,7),(8,4,'USADO',NULL,'/subidas/bienes/c16058b4-4ca3-431f-90a8-de39128d7a22.png','UNIDADES',7,8,8),(9,50,NULL,'2027-06-30',NULL,'UNIDADES',8,9,9);
/*!40000 ALTER TABLE `bienDonado` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cargaDonacion`
--

DROP TABLE IF EXISTS `cargaDonacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cargaDonacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fechaDeCarga` datetime(6) NOT NULL,
  `donante_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKrp3si4vi2d7ykgm2a69v9fl0s` (`donante_id`),
  CONSTRAINT `FKrp3si4vi2d7ykgm2a69v9fl0s` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cargaDonacion`
--

LOCK TABLES `cargaDonacion` WRITE;
/*!40000 ALTER TABLE `cargaDonacion` DISABLE KEYS */;
INSERT INTO `cargaDonacion` VALUES (1,'Arroz largo fino en paquetes de 1 kg','2026-10-10 02:04:31.285341',1),(2,'Sillas de madera','2026-10-10 02:04:31.320069',1),(3,'Leche larga vida en cajas de 1 litro','2026-10-10 02:04:31.339298',2),(4,'Cuadernos y lápices','2026-10-10 02:04:31.357756',2),(5,'Frazadas de dos plazas','2026-10-10 02:04:31.379830',1),(6,'Fideos secos en paquetes de 500 g','2026-10-10 02:04:31.392257',2),(7,'Leche entera larga vida en cajas de 1 litro','2026-10-10 13:00:56.400449',1),(8,'Mesas plegables de madera','2026-10-10 13:01:37.246259',1),(9,'Jabones de tocador de 90 g','2026-10-10 13:02:12.596240',2);
/*!40000 ALTER TABLE `cargaDonacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categoria`
--

DROP TABLE IF EXISTS `categoria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categoria` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `condicion` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombre` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK35t4wyxqrevf09uwx9e9p6o75` (`nombre`),
  CONSTRAINT `categoria_chk_1` CHECK ((`condicion` in (_utf8mb4'PERECEDERO',_utf8mb4'DURABLE')))
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categoria`
--

LOCK TABLES `categoria` WRITE;
/*!40000 ALTER TABLE `categoria` DISABLE KEYS */;
INSERT INTO `categoria` VALUES (1,'PERECEDERO','Alimentos'),(2,'PERECEDERO','Salud'),(3,'DURABLE','Mobiliario'),(4,'DURABLE','Vestimenta'),(5,'DURABLE','Educación'),(6,'PERECEDERO','Higiene personal');
/*!40000 ALTER TABLE `categoria` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `correoRepresentante`
--

DROP TABLE IF EXISTS `correoRepresentante`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `correoRepresentante` (
  `entidad_id` bigint NOT NULL,
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  UNIQUE KEY `UKkeacai731g3yipw7r9gxmxflf` (`email`),
  KEY `FKmbxhk5h755qu0toy36r82x9yo` (`entidad_id`),
  CONSTRAINT `FKmbxhk5h755qu0toy36r82x9yo` FOREIGN KEY (`entidad_id`) REFERENCES `entidadBeneficiaria` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `correoRepresentante`
--

LOCK TABLES `correoRepresentante` WRITE;
/*!40000 ALTER TABLE `correoRepresentante` DISABLE KEYS */;
INSERT INTO `correoRepresentante` VALUES (2,'juanperez+merendero@gmail.com'),(3,'juanperez+escuela@gmail.com'),(1,'juanperez@gmail.com');
/*!40000 ALTER TABLE `correoRepresentante` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `donacion`
--

DROP TABLE IF EXISTS `donacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `donacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `estadoFisico` enum('NUEVO','USADO') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fechaVencimiento` date DEFAULT NULL,
  `donante_id` bigint NOT NULL,
  `subcategoria_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK6keri2wnyma85uo9r7tmi3hja` (`donante_id`),
  KEY `FK55skdmfuumjpnwdq6xcb3dj9f` (`subcategoria_id`),
  CONSTRAINT `FK55skdmfuumjpnwdq6xcb3dj9f` FOREIGN KEY (`subcategoria_id`) REFERENCES `subcategoria` (`id`),
  CONSTRAINT `FK6keri2wnyma85uo9r7tmi3hja` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`),
  CONSTRAINT `donacion_chk_1` CHECK (((`estadoFisico` is null) or (`estadoFisico` in (_utf8mb4'USADO',_utf8mb4'NUEVO'))))
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `donacion`
--

LOCK TABLES `donacion` WRITE;
/*!40000 ALTER TABLE `donacion` DISABLE KEYS */;
INSERT INTO `donacion` VALUES (1,'Donación de Arroz',NULL,'2027-04-09',1,1),(2,'Donación de Sillas','USADO',NULL,1,8),(3,'Donación de Leche larga vida',NULL,'2027-01-09',2,4),(4,'Donación de Útiles escolares','NUEVO',NULL,2,15),(5,'Donación de Frazadas','NUEVO',NULL,1,12),(6,'Donación de Fideos secos',NULL,'2027-06-09',2,2),(7,'Donación de Leche larga vida',NULL,'2027-01-10',1,4),(8,'Donación de Mesas','USADO',NULL,1,9),(9,'Donación de Jabón de tocador',NULL,'2027-06-30',2,17);
/*!40000 ALTER TABLE `donacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `donante`
--

DROP TABLE IF EXISTS `donante`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `donante` (
  `tipoDonante` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fechaDeAlta` datetime(6) NOT NULL,
  `fechaUltimaActividad` datetime(6) DEFAULT NULL,
  `medioPredeterminado_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKcfv0mlmvv84ki5x9rj44gas20` (`medioPredeterminado_id`),
  CONSTRAINT `FKcfv0mlmvv84ki5x9rj44gas20` FOREIGN KEY (`medioPredeterminado_id`) REFERENCES `medioDeContacto` (`id`),
  CONSTRAINT `donante_chk_1` CHECK ((`tipoDonante` in (_utf8mb4'PERSONA_HUMANA',_utf8mb4'PERSONA_JURIDICA'))),
  CONSTRAINT `donante_chk_2` CHECK ((`tipoDonante` in (_utf8mb4'PERSONA_HUMANA',_utf8mb4'PERSONA_JURIDICA')))
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `donante`
--

LOCK TABLES `donante` WRITE;
/*!40000 ALTER TABLE `donante` DISABLE KEYS */;
INSERT INTO `donante` VALUES ('PERSONA_HUMANA',1,'2026-10-10 02:04:31.166050','2026-10-10 13:01:37.281670',1),('PERSONA_JURIDICA',2,'2026-10-10 02:04:31.227000','2026-10-10 13:02:12.612471',2),('PERSONA_HUMANA',3,'2026-10-10 17:46:43.765513',NULL,5);
/*!40000 ALTER TABLE `donante` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `ejecucionMatchmaking`
--

DROP TABLE IF EXISTS `ejecucionMatchmaking`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ejecucionMatchmaking` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha` datetime(6) NOT NULL,
  `huboCoincidencias` bit(1) NOT NULL,
  `origen` enum('AUTOMATICO','MANUAL') COLLATE utf8mb4_unicode_ci NOT NULL,
  `donacion_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK503dpoxfrlamhfsns77kbusna` (`donacion_id`),
  CONSTRAINT `FK503dpoxfrlamhfsns77kbusna` FOREIGN KEY (`donacion_id`) REFERENCES `donacion` (`id`),
  CONSTRAINT `ejecucionMatchmaking_chk_1` CHECK ((`origen` in (_utf8mb4'AUTOMATICO',_utf8mb4'MANUAL')))
) ENGINE=InnoDB AUTO_INCREMENT=44 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `ejecucionMatchmaking`
--

LOCK TABLES `ejecucionMatchmaking` WRITE;
/*!40000 ALTER TABLE `ejecucionMatchmaking` DISABLE KEYS */;
INSERT INTO `ejecucionMatchmaking` VALUES (1,'2026-10-10 06:47:23.579278',_binary '','AUTOMATICO',5),(2,'2026-10-10 06:47:23.611824',_binary '\0','AUTOMATICO',6),(3,'2026-10-10 13:06:36.779429',_binary '','AUTOMATICO',5),(4,'2026-10-10 13:06:36.790689',_binary '\0','AUTOMATICO',6),(5,'2026-10-10 13:06:36.795684',_binary '','AUTOMATICO',7),(6,'2026-10-10 13:06:36.802957',_binary '\0','AUTOMATICO',8),(7,'2026-10-10 13:06:36.807846',_binary '\0','AUTOMATICO',9),(8,'2026-10-10 13:13:46.101526',_binary '','AUTOMATICO',5),(9,'2026-10-10 13:13:46.112345',_binary '\0','AUTOMATICO',6),(10,'2026-10-10 13:13:46.116149',_binary '\0','AUTOMATICO',8),(11,'2026-10-10 13:13:46.120190',_binary '\0','AUTOMATICO',9),(12,'2026-10-10 13:16:48.015474',_binary '','AUTOMATICO',5),(13,'2026-10-10 13:16:48.037440',_binary '\0','AUTOMATICO',6),(14,'2026-10-10 13:16:48.044479',_binary '\0','AUTOMATICO',8),(15,'2026-10-10 13:16:48.057202',_binary '\0','AUTOMATICO',9),(16,'2026-10-10 13:16:49.799345',_binary '','AUTOMATICO',5),(17,'2026-10-10 13:16:49.812574',_binary '\0','AUTOMATICO',6),(18,'2026-10-10 13:16:49.820070',_binary '\0','AUTOMATICO',8),(19,'2026-10-10 13:16:49.826146',_binary '\0','AUTOMATICO',9),(20,'2026-10-10 13:19:48.332239',_binary '','AUTOMATICO',5),(21,'2026-10-10 13:19:48.342781',_binary '\0','AUTOMATICO',6),(22,'2026-10-10 13:19:48.346419',_binary '\0','AUTOMATICO',8),(23,'2026-10-10 13:19:48.350538',_binary '\0','AUTOMATICO',9),(24,'2026-10-10 13:19:50.034592',_binary '','AUTOMATICO',5),(25,'2026-10-10 13:19:50.045778',_binary '\0','AUTOMATICO',6),(26,'2026-10-10 13:19:50.051905',_binary '\0','AUTOMATICO',8),(27,'2026-10-10 13:19:50.057271',_binary '\0','AUTOMATICO',9),(28,'2026-10-10 13:20:56.810023',_binary '','AUTOMATICO',5),(29,'2026-10-10 13:20:56.821940',_binary '\0','AUTOMATICO',6),(30,'2026-10-10 13:20:56.826534',_binary '\0','AUTOMATICO',8),(31,'2026-10-10 13:20:56.830845',_binary '\0','AUTOMATICO',9),(32,'2026-10-10 13:21:48.683014',_binary '','AUTOMATICO',5),(33,'2026-10-10 13:21:48.689968',_binary '\0','AUTOMATICO',6),(34,'2026-10-10 13:21:48.692948',_binary '\0','AUTOMATICO',8),(35,'2026-10-10 13:21:48.695722',_binary '\0','AUTOMATICO',9),(36,'2026-10-10 13:21:49.965144',_binary '','AUTOMATICO',5),(37,'2026-10-10 13:21:49.979058',_binary '\0','AUTOMATICO',6),(38,'2026-10-10 13:21:49.986295',_binary '\0','AUTOMATICO',8),(39,'2026-10-10 13:21:49.992602',_binary '\0','AUTOMATICO',9),(40,'2026-10-10 13:24:58.303236',_binary '','AUTOMATICO',5),(41,'2026-10-10 13:24:58.320578',_binary '\0','AUTOMATICO',6),(42,'2026-10-10 13:24:58.323923',_binary '\0','AUTOMATICO',8),(43,'2026-10-10 13:24:58.326908',_binary '\0','AUTOMATICO',9);
/*!40000 ALTER TABLE `ejecucionMatchmaking` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `entidadBeneficiaria`
--

DROP TABLE IF EXISTS `entidadBeneficiaria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `entidadBeneficiaria` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `altura` int DEFAULT NULL,
  `calle` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `codigoPostal` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `departamento` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `localidad` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `piso` int DEFAULT NULL,
  `provincia` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `latitud` double DEFAULT NULL,
  `longitud` double DEFAULT NULL,
  `medioContacto_tipo` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `medioContacto_valor` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `razonSocial` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tipoEntidad` enum('COMEDOR_COMUNITARIO','ESCUELA','HOSPITAL_PUBLICO','MERENDERO','ONG_ASOCIADA') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `entidadBeneficiaria_chk_1` CHECK ((`tipoEntidad` in (_utf8mb4'COMEDOR_COMUNITARIO',_utf8mb4'HOSPITAL_PUBLICO',_utf8mb4'ESCUELA',_utf8mb4'MERENDERO',_utf8mb4'ONG_ASOCIADA'))),
  CONSTRAINT `entidadBeneficiaria_chk_2` CHECK ((`medioContacto_tipo` in (_utf8mb4'WHATSAPP',_utf8mb4'SMS',_utf8mb4'EMAIL')))
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `entidadBeneficiaria`
--

LOCK TABLES `entidadBeneficiaria` WRITE;
/*!40000 ALTER TABLE `entidadBeneficiaria` DISABLE KEYS */;
INSERT INTO `entidadBeneficiaria` VALUES (1,2340,'Av. Amancio Alcorta','C1283',NULL,'Barracas',NULL,'Ciudad Autónoma de Buenos Aires',-34.6405224,-58.3907006,'WHATSAPP','+541143000000','Comedor Los Girasoles','COMEDOR_COMUNITARIO'),(2,3200,'Av. Caseros','C1263',NULL,'Parque Patricios',NULL,'Ciudad Autónoma de Buenos Aires',-34.637824,-58.408861,'WHATSAPP','+541143000001','Merendero Los Peques','MERENDERO'),(3,650,'Bulnes','C1194',NULL,'Almagro',NULL,'Ciudad Autónoma de Buenos Aires',-34.6039961,-58.4182399,'WHATSAPP','+541143000002','Escuela N° 14','ESCUELA');
/*!40000 ALTER TABLE `entidadBeneficiaria` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `estadoDonacion`
--

DROP TABLE IF EXISTS `estadoDonacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `estadoDonacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `estado` enum('ASIGNACION_REALIZADA','ENTREGADA','ENTREGA_FALLIDA','EN_DEPOSITO','EN_TRASLADO','LISTA_PARA_ENTREGAR','VENCIDA') COLLATE utf8mb4_unicode_ci NOT NULL,
  `fecha` datetime(6) NOT NULL,
  `motivo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `donacion_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK3l4jwobyblcpb4qch5xvqairu` (`donacion_id`),
  CONSTRAINT `FK3l4jwobyblcpb4qch5xvqairu` FOREIGN KEY (`donacion_id`) REFERENCES `donacion` (`id`),
  CONSTRAINT `estadoDonacion_chk_1` CHECK ((`estado` in (_utf8mb4'EN_DEPOSITO',_utf8mb4'ASIGNACION_REALIZADA',_utf8mb4'LISTA_PARA_ENTREGAR',_utf8mb4'EN_TRASLADO',_utf8mb4'ENTREGADA',_utf8mb4'ENTREGA_FALLIDA',_utf8mb4'VENCIDA')))
) ENGINE=InnoDB AUTO_INCREMENT=29 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `estadoDonacion`
--

LOCK TABLES `estadoDonacion` WRITE;
/*!40000 ALTER TABLE `estadoDonacion` DISABLE KEYS */;
INSERT INTO `estadoDonacion` VALUES (1,'EN_DEPOSITO','2026-10-10 02:04:31.293277',NULL,1),(2,'ASIGNACION_REALIZADA','2026-10-10 02:04:31.309656',NULL,1),(3,'EN_DEPOSITO','2026-10-10 02:04:31.322989',NULL,2),(4,'ASIGNACION_REALIZADA','2026-10-10 02:04:31.332054',NULL,2),(5,'EN_DEPOSITO','2026-10-10 02:04:31.342078',NULL,3),(6,'ASIGNACION_REALIZADA','2026-10-10 02:04:31.350821',NULL,3),(7,'EN_DEPOSITO','2026-10-10 02:04:31.360360',NULL,4),(8,'ASIGNACION_REALIZADA','2026-10-10 02:04:31.368936',NULL,4),(9,'EN_DEPOSITO','2026-10-10 02:04:31.383179',NULL,5),(10,'EN_DEPOSITO','2026-10-10 02:04:31.395594',NULL,6),(11,'LISTA_PARA_ENTREGAR','2026-10-10 07:02:06.852978',NULL,1),(12,'LISTA_PARA_ENTREGAR','2026-10-10 07:02:06.871491',NULL,2),(13,'LISTA_PARA_ENTREGAR','2026-10-10 07:02:06.887497',NULL,3),(14,'LISTA_PARA_ENTREGAR','2026-10-10 07:02:06.897818',NULL,4),(15,'EN_TRASLADO','2026-10-10 07:03:38.580188',NULL,1),(16,'EN_TRASLADO','2026-10-10 07:03:38.612276',NULL,2),(17,'EN_TRASLADO','2026-10-10 07:03:38.631094',NULL,3),(18,'EN_TRASLADO','2026-10-10 07:03:38.648755',NULL,4),(19,'ENTREGADA','2026-10-10 07:38:10.815752',NULL,1),(20,'ENTREGADA','2026-10-10 07:38:10.910112',NULL,2),(21,'ENTREGA_FALLIDA','2026-10-10 07:39:58.030623','La entidad estaba cerrada: Llegamos a las 16 y el merendero tenía la persiana baja.',3),(22,'EN_DEPOSITO','2026-10-10 13:00:56.426952',NULL,7),(23,'EN_DEPOSITO','2026-10-10 13:01:37.283414',NULL,8),(24,'EN_DEPOSITO','2026-10-10 13:02:12.612992',NULL,9),(25,'ASIGNACION_REALIZADA','2026-10-10 13:06:52.659356',NULL,7),(26,'LISTA_PARA_ENTREGAR','2026-10-10 13:07:36.462393',NULL,7),(27,'ENTREGA_FALLIDA','2026-10-10 13:10:13.828817','La entidad estaba cerrada: La escuela cerró antes por una jornada institucional.',4),(28,'EN_TRASLADO','2026-10-10 13:10:25.388149',NULL,7);
/*!40000 ALTER TABLE `estadoDonacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `frecuencia`
--

DROP TABLE IF EXISTS `frecuencia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `frecuencia` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidadDeDias` int NOT NULL,
  `nombre` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKaw3i4l9w7ai8i73pyisy9gqrp` (`nombre`),
  CONSTRAINT `frecuencia_chk_1` CHECK ((`cantidadDeDias` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `frecuencia`
--

LOCK TABLES `frecuencia` WRITE;
/*!40000 ALTER TABLE `frecuencia` DISABLE KEYS */;
INSERT INTO `frecuencia` VALUES (1,30,'Mensual'),(2,7,'Semanal');
/*!40000 ALTER TABLE `frecuencia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `medioDeContacto`
--

DROP TABLE IF EXISTS `medioDeContacto`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `medioDeContacto` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tipo` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `valor` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `donante_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK42px4gxf1cnbwd4chbr02klhr` (`donante_id`),
  CONSTRAINT `FK42px4gxf1cnbwd4chbr02klhr` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`),
  CONSTRAINT `medioDeContacto_chk_1` CHECK ((`tipo` in (_utf8mb4'WHATSAPP',_utf8mb4'SMS',_utf8mb4'EMAIL')))
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `medioDeContacto`
--

LOCK TABLES `medioDeContacto` WRITE;
/*!40000 ALTER TABLE `medioDeContacto` DISABLE KEYS */;
INSERT INTO `medioDeContacto` VALUES (1,'EMAIL','juanperez@gmail.com',1),(2,'EMAIL','juanperez+distribuidora@gmail.com',2),(3,'WHATSAPP','+541155551234',1),(5,'EMAIL','carla.gimenez@donatrack.org.ar',3);
/*!40000 ALTER TABLE `medioDeContacto` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `necesidad`
--

DROP TABLE IF EXISTS `necesidad`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `necesidad` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidadRequerida` double NOT NULL,
  `descripcion` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fechaInicio` datetime(6) DEFAULT NULL,
  `tipo` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `unidad` enum('GRAMOS','KILOGRAMOS','LITROS','UNIDADES') COLLATE utf8mb4_unicode_ci NOT NULL,
  `entidad_id` bigint NOT NULL,
  `frecuencia_id` bigint DEFAULT NULL,
  `subcategoria_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK2m9bqb006jcrl195kgrgoviiu` (`entidad_id`),
  KEY `FK483fwho1n1d62ug6kbh9a1ors` (`frecuencia_id`),
  KEY `FKdogsptqa7ab47nooxa7pe2dgw` (`subcategoria_id`),
  CONSTRAINT `FK2m9bqb006jcrl195kgrgoviiu` FOREIGN KEY (`entidad_id`) REFERENCES `entidadBeneficiaria` (`id`),
  CONSTRAINT `FK483fwho1n1d62ug6kbh9a1ors` FOREIGN KEY (`frecuencia_id`) REFERENCES `frecuencia` (`id`),
  CONSTRAINT `FKdogsptqa7ab47nooxa7pe2dgw` FOREIGN KEY (`subcategoria_id`) REFERENCES `subcategoria` (`id`),
  CONSTRAINT `necesidad_chk_1` CHECK ((`tipo` in (_utf8mb4'EXTRAORDINARIA',_utf8mb4'RECURRENTE'))),
  CONSTRAINT `necesidad_chk_2` CHECK ((`cantidadRequerida` > 0)),
  CONSTRAINT `necesidad_chk_3` CHECK ((`unidad` in (_utf8mb4'KILOGRAMOS',_utf8mb4'GRAMOS',_utf8mb4'LITROS',_utf8mb4'UNIDADES')))
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `necesidad`
--

LOCK TABLES `necesidad` WRITE;
/*!40000 ALTER TABLE `necesidad` DISABLE KEYS */;
INSERT INTO `necesidad` VALUES (1,80,'Arroz para el almuerzo de martes y jueves','2026-10-10 02:04:31.254326','RECURRENTE','KILOGRAMOS',1,1,1),(2,20,'Sillas para el salón comedor',NULL,'EXTRAORDINARIA','UNIDADES',1,NULL,8),(3,60,'Leche para la merienda','2026-10-10 02:04:31.266492','RECURRENTE','LITROS',2,2,4),(4,30,'Frazadas para el invierno',NULL,'EXTRAORDINARIA','UNIDADES',2,NULL,12),(5,100,'Útiles para el primer grado','2026-10-10 02:04:31.276205','RECURRENTE','UNIDADES',3,1,15),(6,50,'Libros para la biblioteca del aula',NULL,'EXTRAORDINARIA','UNIDADES',3,NULL,14);
/*!40000 ALTER TABLE `necesidad` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `personaHumana`
--

DROP TABLE IF EXISTS `personaHumana`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `personaHumana` (
  `apellido` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `altura` int DEFAULT NULL,
  `calle` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `codigoPostal` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `departamento` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `localidad` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `piso` int DEFAULT NULL,
  `provincia` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `numeroDoc` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tipoDocumento` enum('CUIL','CUIT','DNI','PASAPORTE') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fechaNacimiento` date DEFAULT NULL,
  `genero` enum('FEMENINO','MASCULINO','OTRO') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nombre` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `donante_id` bigint NOT NULL,
  PRIMARY KEY (`donante_id`),
  UNIQUE KEY `uk_documento` (`tipoDocumento`,`numeroDoc`),
  CONSTRAINT `FKeujg4gejo63ohtto1t3ax3ko9` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`),
  CONSTRAINT `personaHumana_chk_1` CHECK ((`genero` in (_utf8mb4'FEMENINO',_utf8mb4'MASCULINO',_utf8mb4'OTRO'))),
  CONSTRAINT `personaHumana_chk_2` CHECK ((`tipoDocumento` in (_utf8mb4'DNI',_utf8mb4'PASAPORTE',_utf8mb4'CUIL',_utf8mb4'CUIT')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `personaHumana`
--

LOCK TABLES `personaHumana` WRITE;
/*!40000 ALTER TABLE `personaHumana` DISABLE KEYS */;
INSERT INTO `personaHumana` VALUES ('Pérez',951,'Av. Medrano','C1179',NULL,'Almagro',NULL,'Ciudad Autónoma de Buenos Aires','30111222','DNI','1991-05-10','MASCULINO','Juan',1),('Giménez',5000,'Av. Rivadavia','C1424',NULL,'Caballito',NULL,'Ciudad Autónoma de Buenos Aires','35987654','DNI','1990-10-10','FEMENINO','Carla',3);
/*!40000 ALTER TABLE `personaHumana` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `personaJuridica`
--

DROP TABLE IF EXISTS `personaJuridica`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `personaJuridica` (
  `cuit` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `razonSocial` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tipoOrganizacion` enum('EMPRESA','GUBERNAMENTAL','INSTITUCION','ONG') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `donante_id` bigint NOT NULL,
  `rubro_id` bigint DEFAULT NULL,
  PRIMARY KEY (`donante_id`),
  UNIQUE KEY `uk_cuit` (`cuit`),
  KEY `FK78enxo1xj6sf2nfbctd6ju6sf` (`rubro_id`),
  CONSTRAINT `FK78enxo1xj6sf2nfbctd6ju6sf` FOREIGN KEY (`rubro_id`) REFERENCES `rubro` (`id`),
  CONSTRAINT `FKhpi7xb5k2c325aj2k9c586xea` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`),
  CONSTRAINT `personaJuridica_chk_1` CHECK ((`tipoOrganizacion` in (_utf8mb4'GUBERNAMENTAL',_utf8mb4'ONG',_utf8mb4'EMPRESA',_utf8mb4'INSTITUCION')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `personaJuridica`
--

LOCK TABLES `personaJuridica` WRITE;
/*!40000 ALTER TABLE `personaJuridica` DISABLE KEYS */;
INSERT INTO `personaJuridica` VALUES ('30712345671','Distribuidora del Sur S.A.','EMPRESA',2,1);
/*!40000 ALTER TABLE `personaJuridica` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `representante`
--

DROP TABLE IF EXISTS `representante`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `representante` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `apellido` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `medioContacto_tipo` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `medioContacto_valor` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nombre` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `personaJuridica_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK9y97jqg1ygoap0nma18k6oc7l` (`personaJuridica_id`),
  CONSTRAINT `FK9y97jqg1ygoap0nma18k6oc7l` FOREIGN KEY (`personaJuridica_id`) REFERENCES `personaJuridica` (`donante_id`),
  CONSTRAINT `representante_chk_1` CHECK ((`medioContacto_tipo` in (_utf8mb4'WHATSAPP',_utf8mb4'SMS',_utf8mb4'EMAIL')))
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `representante`
--

LOCK TABLES `representante` WRITE;
/*!40000 ALTER TABLE `representante` DISABLE KEYS */;
INSERT INTO `representante` VALUES (1,'Pérez','EMAIL','juanperez+distribuidora@gmail.com','Juan',2);
/*!40000 ALTER TABLE `representante` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rubro`
--

DROP TABLE IF EXISTS `rubro`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rubro` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK789o0ro5qsu5fjkh0ogrf0dc5` (`nombre`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rubro`
--

LOCK TABLES `rubro` WRITE;
/*!40000 ALTER TABLE `rubro` DISABLE KEYS */;
INSERT INTO `rubro` VALUES (1,'Alimentación');
/*!40000 ALTER TABLE `rubro` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `scoreNecesidad`
--

DROP TABLE IF EXISTS `scoreNecesidad`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `scoreNecesidad` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `posicion` int NOT NULL,
  `score` double NOT NULL,
  `algoritmo_id` bigint NOT NULL,
  `necesidad_id` bigint NOT NULL,
  `ejecucion_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKgb2j7khjl9ihp4sjg0bjbwkny` (`algoritmo_id`),
  KEY `FKsf51xjj0owi4kcitx4bkupwmj` (`necesidad_id`),
  KEY `FKjfw9fgy5c6cp5bouhfh7so1jg` (`ejecucion_id`),
  CONSTRAINT `FKgb2j7khjl9ihp4sjg0bjbwkny` FOREIGN KEY (`algoritmo_id`) REFERENCES `algoritmoAsignacion` (`id`),
  CONSTRAINT `FKjfw9fgy5c6cp5bouhfh7so1jg` FOREIGN KEY (`ejecucion_id`) REFERENCES `ejecucionMatchmaking` (`id`),
  CONSTRAINT `FKsf51xjj0owi4kcitx4bkupwmj` FOREIGN KEY (`necesidad_id`) REFERENCES `necesidad` (`id`),
  CONSTRAINT `scoreNecesidad_chk_1` CHECK ((`score` between 0 and 1)),
  CONSTRAINT `scoreNecesidad_chk_2` CHECK ((`posicion` between 1 and 10))
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `scoreNecesidad`
--

LOCK TABLES `scoreNecesidad` WRITE;
/*!40000 ALTER TABLE `scoreNecesidad` DISABLE KEYS */;
INSERT INTO `scoreNecesidad` VALUES (1,1,0.44096,1,4,1),(2,1,1,2,4,1),(3,1,0.44096,1,4,3),(4,1,1,2,4,3),(5,1,0.6396694214876033,1,3,5),(6,1,1,2,3,5),(7,1,0.44096,1,4,8),(8,1,1,2,4,8),(9,1,0.44096,1,4,12),(10,1,1,2,4,12),(11,1,0.44096,1,4,16),(12,1,1,2,4,16),(13,1,0.44096,1,4,20),(14,1,1,2,4,20),(15,1,0.44096,1,4,24),(16,1,1,2,4,24),(17,1,0.44096,1,4,28),(18,1,1,2,4,28),(19,1,0.44096,1,4,32),(20,1,1,2,4,32),(21,1,0.44096,1,4,36),(22,1,1,2,4,36),(23,1,0.44096,1,4,40),(24,1,1,2,4,40);
/*!40000 ALTER TABLE `scoreNecesidad` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `subcategoria`
--

DROP TABLE IF EXISTS `subcategoria`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `subcategoria` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `categoria_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKmh7cb7m4a5vvvhg5js699qnxk` (`categoria_id`),
  CONSTRAINT `FKmh7cb7m4a5vvvhg5js699qnxk` FOREIGN KEY (`categoria_id`) REFERENCES `categoria` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `subcategoria`
--

LOCK TABLES `subcategoria` WRITE;
/*!40000 ALTER TABLE `subcategoria` DISABLE KEYS */;
INSERT INTO `subcategoria` VALUES (1,'Arroz',1),(2,'Fideos secos',1),(3,'Legumbres secas',1),(4,'Leche larga vida',1),(5,'Medicamentos de venta libre',2),(6,'Elementos de higiene',2),(7,'Primeros auxilios',2),(8,'Sillas',3),(9,'Mesas',3),(10,'Bibliotecas',3),(11,'Camperas de abrigo',4),(12,'Frazadas',4),(13,'Calzado',4),(14,'Libros',5),(15,'Útiles escolares',5),(16,'Material didáctico',5),(17,'Jabón de tocador',6);
/*!40000 ALTER TABLE `subcategoria` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Current Database: `auth_service`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `auth_service` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `auth_service`;

--
-- Table structure for table `perfil`
--

DROP TABLE IF EXISTS `perfil`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `perfil` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `persona_id` bigint DEFAULT NULL,
  `rol` enum('ADMIN','CHOFER','DONANTE','ENTIDAD') COLLATE utf8mb4_unicode_ci NOT NULL,
  `usuario_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKno01a8iut56nipcu6qdnxgeg5` (`usuario_id`),
  CONSTRAINT `FKno01a8iut56nipcu6qdnxgeg5` FOREIGN KEY (`usuario_id`) REFERENCES `usuario` (`id`),
  CONSTRAINT `perfil_chk_1` CHECK ((`rol` in (_utf8mb4'DONANTE',_utf8mb4'ENTIDAD',_utf8mb4'ADMIN',_utf8mb4'CHOFER')))
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `perfil`
--

LOCK TABLES `perfil` WRITE;
/*!40000 ALTER TABLE `perfil` DISABLE KEYS */;
INSERT INTO `perfil` VALUES (1,NULL,'ADMIN',1),(2,1,'DONANTE',2),(3,1,'ENTIDAD',2),(4,1000,'CHOFER',3),(5,1001,'CHOFER',4),(6,3,'DONANTE',5);
/*!40000 ALTER TABLE `perfil` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `usuario`
--

DROP TABLE IF EXISTS `usuario`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `usuario` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `contraseniaHash` varchar(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombreDeUsuario` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK5171l57faosmj8myawaucatdw` (`email`),
  UNIQUE KEY `UK2pdbs8y9cq4dlld0pjiutr057` (`nombreDeUsuario`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `usuario`
--

LOCK TABLES `usuario` WRITE;
/*!40000 ALTER TABLE `usuario` DISABLE KEYS */;
INSERT INTO `usuario` VALUES (1,'$2a$10$3GEwfDtIOnRERyT2UNaRleLMDe3fHRin5aDgQEd/rhL619C79z31W','admin@donatrack.org','admin'),(2,'$2a$10$0evOebPsARpsKad4fifJAeAC12AX1QE.7Ye.vJsrLpPMZ4GfTU4ye','juanperez@gmail.com','juanperez'),(3,'$2a$10$nKz4vJAzI6d.bWFAU1NK4eMrkxaKFUEeHHLMMGOo4SjiwPj2Q8tIe','juanperez+chofer@gmail.com','choferjuan'),(4,'$2a$10$M.wFyk5y8R7An6BqwX61guTOLUoQfKUv50Xt.eV0LwsSZUSqGvhLS','marta.suarez@donatrack.org.ar','martasuarez'),(5,'$2a$10$.bRXrfYsaFVVyb1wU65Rv.0y9H0oCvnDimiWCew/Fhg8NF4Y3fWRq','carla.gimenez@donatrack.org.ar','carlagimenez');
/*!40000 ALTER TABLE `usuario` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Current Database: `incentivos_service`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `incentivos_service` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `incentivos_service`;

--
-- Table structure for table `analiticaEntidadAyudada`
--

DROP TABLE IF EXISTS `analiticaEntidadAyudada`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `analiticaEntidadAyudada` (
  `analiticaMensual_id` bigint NOT NULL,
  `entidad_id` bigint NOT NULL,
  PRIMARY KEY (`analiticaMensual_id`,`entidad_id`),
  CONSTRAINT `FKb49q1ubyon32ulngpe0bhjv8v` FOREIGN KEY (`analiticaMensual_id`) REFERENCES `analiticaMensual` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `analiticaEntidadAyudada`
--

LOCK TABLES `analiticaEntidadAyudada` WRITE;
/*!40000 ALTER TABLE `analiticaEntidadAyudada` DISABLE KEYS */;
INSERT INTO `analiticaEntidadAyudada` VALUES (1,1);
/*!40000 ALTER TABLE `analiticaEntidadAyudada` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `analiticaMensual`
--

DROP TABLE IF EXISTS `analiticaMensual`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `analiticaMensual` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `anioYMes` varchar(7) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `misionesCompletadas` int NOT NULL,
  `donante_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK4rovjjfbtvqe9tqks1b1px4bu` (`donante_id`,`anioYMes`),
  KEY `idx_analiticaMensual_periodo` (`anioYMes`),
  CONSTRAINT `FKr3olbwx7w3ikyqbrb2o6c50a0` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `analiticaMensual`
--

LOCK TABLES `analiticaMensual` WRITE;
/*!40000 ALTER TABLE `analiticaMensual` DISABLE KEYS */;
INSERT INTO `analiticaMensual` VALUES (1,'2026-10',1,2),(2,'2026-10',1,1);
/*!40000 ALTER TABLE `analiticaMensual` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `bienDonado`
--

DROP TABLE IF EXISTS `bienDonado`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `bienDonado` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `cantidad` double NOT NULL,
  `categoria_id` bigint DEFAULT NULL,
  `subcategoria_id` bigint DEFAULT NULL,
  `unidad` enum('GRAMOS','KILOGRAMOS','LITROS','UNIDADES') COLLATE utf8mb4_unicode_ci NOT NULL,
  `cargaDonacion_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK1sctihq7ltbfrayh7qnxcgda9` (`cargaDonacion_id`),
  CONSTRAINT `FK1sctihq7ltbfrayh7qnxcgda9` FOREIGN KEY (`cargaDonacion_id`) REFERENCES `cargaDonacion` (`id`),
  CONSTRAINT `bienDonado_chk_1` CHECK ((`unidad` in (_utf8mb4'KILOGRAMOS',_utf8mb4'GRAMOS',_utf8mb4'LITROS',_utf8mb4'UNIDADES'))),
  CONSTRAINT `bienDonado_chk_2` CHECK ((`cantidad` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `bienDonado`
--

LOCK TABLES `bienDonado` WRITE;
/*!40000 ALTER TABLE `bienDonado` DISABLE KEYS */;
INSERT INTO `bienDonado` VALUES (1,12,3,8,'UNIDADES',1),(2,40,1,4,'LITROS',2),(3,80,5,15,'UNIDADES',3),(4,15,4,12,'UNIDADES',4),(5,100,1,2,'KILOGRAMOS',5),(6,50,1,1,'KILOGRAMOS',6),(7,20,1,4,'LITROS',7),(8,4,3,9,'UNIDADES',8),(9,50,6,17,'UNIDADES',9);
/*!40000 ALTER TABLE `bienDonado` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cargaDonacion`
--

DROP TABLE IF EXISTS `cargaDonacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cargaDonacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fechaCarga` datetime(6) NOT NULL,
  `idExterno` bigint NOT NULL,
  `analiticaMensual_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKrrcegcljcdv80nkffb7r7fupb` (`idExterno`),
  KEY `FK2l5yjf80tui3vvi86okpbpq2g` (`analiticaMensual_id`),
  CONSTRAINT `FK2l5yjf80tui3vvi86okpbpq2g` FOREIGN KEY (`analiticaMensual_id`) REFERENCES `analiticaMensual` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cargaDonacion`
--

LOCK TABLES `cargaDonacion` WRITE;
/*!40000 ALTER TABLE `cargaDonacion` DISABLE KEYS */;
INSERT INTO `cargaDonacion` VALUES (1,'Sillas de madera','2026-10-10 02:04:31.320069',2,1),(2,'Leche larga vida en cajas de 1 litro','2026-10-10 02:04:31.339298',3,2),(3,'Cuadernos y lápices','2026-10-10 02:04:31.357756',4,2),(4,'Frazadas de dos plazas','2026-10-10 02:04:31.379830',5,1),(5,'Fideos secos en paquetes de 500 g','2026-10-10 02:04:31.392257',6,2),(6,'Arroz largo fino en paquetes de 1 kg','2026-10-10 02:04:31.285341',1,1),(7,'Leche entera larga vida en cajas de 1 litro','2026-10-10 13:00:56.400449',7,1),(8,'Mesas plegables de madera','2026-10-10 13:01:37.246259',8,1),(9,'Jabones de tocador de 90 g','2026-10-10 13:02:12.596240',9,2);
/*!40000 ALTER TABLE `cargaDonacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categoriaDonante`
--

DROP TABLE IF EXISTS `categoriaDonante`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categoriaDonante` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `nombre` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `proximaCategoria_id` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKkqqxdinj0naa9117avioolj7v` (`nombre`),
  UNIQUE KEY `UK6a2nvhnaptf2ebd6vlrgcwr0q` (`proximaCategoria_id`),
  CONSTRAINT `FKkbp8jdwteda58r7gk9mi7ih72` FOREIGN KEY (`proximaCategoria_id`) REFERENCES `categoriaDonante` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categoriaDonante`
--

LOCK TABLES `categoriaDonante` WRITE;
/*!40000 ALTER TABLE `categoriaDonante` DISABLE KEYS */;
INSERT INTO `categoriaDonante` VALUES (1,'Transformador',NULL),(2,'Sostenedor',1),(3,'Colaborador',2);
/*!40000 ALTER TABLE `categoriaDonante` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `donante`
--

DROP TABLE IF EXISTS `donante`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `donante` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fechaDeAlta` datetime(6) DEFAULT NULL,
  `idExterno` bigint NOT NULL,
  `nombre` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `categoria_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKnm0u655qtcps7l5lkdva0qalg` (`idExterno`),
  KEY `FKnjlrfxd6taf74rff0irhw60q4` (`categoria_id`),
  CONSTRAINT `FKnjlrfxd6taf74rff0irhw60q4` FOREIGN KEY (`categoria_id`) REFERENCES `categoriaDonante` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `donante`
--

LOCK TABLES `donante` WRITE;
/*!40000 ALTER TABLE `donante` DISABLE KEYS */;
INSERT INTO `donante` VALUES (1,'2026-10-10 02:04:31.227000',2,'Distribuidora del Sur S.A.',3),(2,'2026-10-10 02:04:31.166050',1,'Juan Pérez',3),(4,NULL,3,'Carla Giménez',3);
/*!40000 ALTER TABLE `donante` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `donanteInsignia`
--

DROP TABLE IF EXISTS `donanteInsignia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `donanteInsignia` (
  `donante_id` bigint NOT NULL,
  `insignia_id` bigint NOT NULL,
  `obtenidaEn` datetime(6) NOT NULL,
  `visible` bit(1) NOT NULL,
  PRIMARY KEY (`donante_id`,`insignia_id`),
  KEY `FK40bwa5eptntv4pp8v34j5wf19` (`insignia_id`),
  CONSTRAINT `FK40bwa5eptntv4pp8v34j5wf19` FOREIGN KEY (`insignia_id`) REFERENCES `insignia` (`id`),
  CONSTRAINT `FKqp5ij83h7esfvkhmcofg8y8wk` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `donanteInsignia`
--

LOCK TABLES `donanteInsignia` WRITE;
/*!40000 ALTER TABLE `donanteInsignia` DISABLE KEYS */;
INSERT INTO `donanteInsignia` VALUES (1,12,'2026-10-10 02:04:41.709360',_binary ''),(2,12,'2026-10-10 02:04:41.752575',_binary '');
/*!40000 ALTER TABLE `donanteInsignia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `insignia`
--

DROP TABLE IF EXISTS `insignia`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `insignia` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `imagen` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `nombre` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `mision_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK910q2qqar0ieq1uvif3mn3wj3` (`mision_id`),
  CONSTRAINT `FK2hcvn23hh63c34tf43soxnsph` FOREIGN KEY (`mision_id`) REFERENCES `mision` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `insignia`
--

LOCK TABLES `insignia` WRITE;
/*!40000 ALTER TABLE `insignia` DISABLE KEYS */;
INSERT INTO `insignia` VALUES (1,'Por un año entero de aportes mes a mes.','insignias/ciclo-completo.png','Ciclo Completo',1),(2,'Por llegar a cinco tipos de necesidad distintos.','insignias/alcance.png','Alcance',2),(3,'Por una donación de más de mil bienes.','insignias/magnitud.png','Magnitud',3),(4,'Por veinticinco entregas confirmadas.','insignias/trayectoria.png','Trayectoria',4),(5,'Por dos años sosteniendo la red sin interrupciones.','insignias/pilar.png','Pilar',5),(6,'Por donar tres meses seguidos.','insignias/constancia.png','Constancia',6),(7,'Por cubrir necesidades de distinto tipo.','insignias/variedad.png','Variedad',7),(8,'Por una donación de gran cantidad de bienes.','insignias/volumen.png','Volumen',8),(9,'Por cinco donaciones que llegaron a destino.','insignias/impacto.png','Impacto',9),(10,'Por medio año de aportes ininterrumpidos.','insignias/sostén.png','Sostén',10),(11,'Por una donación de escala excepcional.','insignias/escala.png','Escala',11),(12,'Por una primera donación de volumen.','insignias/empuje.png','Empuje',12),(13,'Por sostener el hábito durante dos meses.','insignias/arranque.png','Arranque',13),(14,'Por aportar en más de un tipo de necesidad.','insignias/apertura.png','Apertura',14),(15,'Por la primera donación que llegó a destino.','insignias/destino.png','Destino',15);
/*!40000 ALTER TABLE `insignia` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `mision`
--

DROP TABLE IF EXISTS `mision`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `mision` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `activa` bit(1) NOT NULL,
  `descripcion` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `estrategiaMision` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `nombre` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `objetivo` int NOT NULL,
  `categoria_id` bigint NOT NULL,
  `orden` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FKd9ve8ypgs851r7b3ikdi62v8o` (`categoria_id`),
  CONSTRAINT `FKd9ve8ypgs851r7b3ikdi62v8o` FOREIGN KEY (`categoria_id`) REFERENCES `categoriaDonante` (`id`),
  CONSTRAINT `mision_chk_1` CHECK ((`estrategiaMision` in (_utf8mb4'RACHA',_utf8mb4'COMPLETITUD',_utf8mb4'HABIL_DONADOR',_utf8mb4'DONACION_EXITOSA'))),
  CONSTRAINT `mision_chk_2` CHECK ((`objetivo` > 0))
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `mision`
--

LOCK TABLES `mision` WRITE;
/*!40000 ALTER TABLE `mision` DISABLE KEYS */;
INSERT INTO `mision` VALUES (1,_binary '','Doná durante 12 meses consecutivos.','RACHA','Compromiso Anual',12,1,0),(2,_binary '','Doná bienes de 5 categorías distintas.','COMPLETITUD','Cobertura Total',5,1,1),(3,_binary '','Registrá una donación de más de 1000 bienes.','HABIL_DONADOR','Donador Mayor',1000,1,2),(4,_binary '','Lográ 25 donaciones recibidas por entidades beneficiarias.','DONACION_EXITOSA','Red de Impacto',25,1,3),(5,_binary '','Doná durante 24 meses consecutivos.','RACHA','Pilar de la Red',24,1,4),(6,_binary '','Realizá una donación durante 3 meses consecutivos.','RACHA','Racha',3,2,0),(7,_binary '','Doná bienes de 3 categorías distintas.','COMPLETITUD','Completitud',3,2,1),(8,_binary '','Registrá una donación de más de 100 bienes.','HABIL_DONADOR','Hábil Donador',100,2,2),(9,_binary '','Lográ 5 donaciones recibidas por una entidad beneficiaria.','DONACION_EXITOSA','Donaciones Exitosas',5,2,3),(10,_binary '','Doná durante 6 meses consecutivos.','RACHA','Racha Extendida',6,2,4),(11,_binary '','Registrá una donación de más de 500 bienes.','HABIL_DONADOR','Gran Donador',500,2,5),(12,_binary '','Registrá una donación de más de 20 bienes.','HABIL_DONADOR','Manos a la Obra',20,3,0),(13,_binary '','Realizá una donación durante 2 meses consecutivos.','RACHA','Primeros Pasos',2,3,1),(14,_binary '','Doná bienes de 2 categorías distintas.','COMPLETITUD','Doble Aporte',2,3,2),(15,_binary '','Lográ 1 donación recibida por una entidad beneficiaria.','DONACION_EXITOSA','Primera Entrega',1,3,3);
/*!40000 ALTER TABLE `mision` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `misionCompletada`
--

DROP TABLE IF EXISTS `misionCompletada`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `misionCompletada` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `descripcion` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `fechaCompletada` datetime(6) NOT NULL,
  `nombre` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `objetivo` int NOT NULL,
  `categoria_id` bigint NOT NULL,
  `donante_id` bigint NOT NULL,
  `mision_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKaywpt00p83qiveek1f4koyqk` (`categoria_id`),
  KEY `FK4qi6cf8qe9hvdyny80t2bexj4` (`donante_id`),
  KEY `FK6f0efj3naqfwi6ee9rb3d1mfk` (`mision_id`),
  CONSTRAINT `FK4qi6cf8qe9hvdyny80t2bexj4` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`),
  CONSTRAINT `FK6f0efj3naqfwi6ee9rb3d1mfk` FOREIGN KEY (`mision_id`) REFERENCES `mision` (`id`),
  CONSTRAINT `FKaywpt00p83qiveek1f4koyqk` FOREIGN KEY (`categoria_id`) REFERENCES `categoriaDonante` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `misionCompletada`
--

LOCK TABLES `misionCompletada` WRITE;
/*!40000 ALTER TABLE `misionCompletada` DISABLE KEYS */;
INSERT INTO `misionCompletada` VALUES (1,'Registrá una donación de más de 20 bienes.','2026-10-10 02:04:41.707800','Manos a la Obra',20,3,1,12),(2,'Registrá una donación de más de 20 bienes.','2026-10-10 02:04:41.752159','Manos a la Obra',20,3,2,12);
/*!40000 ALTER TABLE `misionCompletada` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `posicionRanking`
--

DROP TABLE IF EXISTS `posicionRanking`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `posicionRanking` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `bienesAportados` double NOT NULL,
  `donaciones` int NOT NULL,
  `misionesCompletadas` int NOT NULL,
  `nombreDonante` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `puesto` int NOT NULL,
  `donante_id` bigint NOT NULL,
  `rankingMensual_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKhwf2yntlquvqilfmlgi4j0ul4` (`rankingMensual_id`,`donante_id`),
  UNIQUE KEY `UKeismr373fgin4hwgiv30f5on1` (`rankingMensual_id`,`puesto`),
  KEY `FKfr3vdplg53m3hwgav8xdxtnl1` (`donante_id`),
  CONSTRAINT `FKf5vhqbs8ic4roefuh2ooxfqa6` FOREIGN KEY (`rankingMensual_id`) REFERENCES `rankingMensual` (`id`),
  CONSTRAINT `FKfr3vdplg53m3hwgav8xdxtnl1` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `posicionRanking`
--

LOCK TABLES `posicionRanking` WRITE;
/*!40000 ALTER TABLE `posicionRanking` DISABLE KEYS */;
INSERT INTO `posicionRanking` VALUES (1,101,5,1,'Juan Pérez',1,2,1),(2,270,4,1,'Distribuidora del Sur S.A.',2,1,1);
/*!40000 ALTER TABLE `posicionRanking` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `progresoMision`
--

DROP TABLE IF EXISTS `progresoMision`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `progresoMision` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fechaInicio` datetime(6) NOT NULL,
  `fechaUltimaActualizacion` datetime(6) NOT NULL,
  `progreso` int NOT NULL,
  `donante_id` bigint NOT NULL,
  `mision_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK5hygbkld8ybujlkxt9d21dg3c` (`donante_id`),
  KEY `FK3jnjkbunqxmsgsyv4t3ip8cna` (`mision_id`),
  CONSTRAINT `FK3jnjkbunqxmsgsyv4t3ip8cna` FOREIGN KEY (`mision_id`) REFERENCES `mision` (`id`),
  CONSTRAINT `FKcxa69o0ovwptqr0xdnc1uxtka` FOREIGN KEY (`donante_id`) REFERENCES `donante` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `progresoMision`
--

LOCK TABLES `progresoMision` WRITE;
/*!40000 ALTER TABLE `progresoMision` DISABLE KEYS */;
INSERT INTO `progresoMision` VALUES (1,'2026-10-10 02:04:41.709429','2026-10-10 13:02:12.648383',1,1,13),(2,'2026-10-10 02:04:41.752591','2026-10-10 13:01:37.344770',1,2,13),(3,'2026-10-10 17:46:43.951331','2026-10-10 17:46:43.951367',0,4,12);
/*!40000 ALTER TABLE `progresoMision` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rankingMensual`
--

DROP TABLE IF EXISTS `rankingMensual`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rankingMensual` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `generadoEn` datetime(6) NOT NULL,
  `anioYMes` varchar(7) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK434t9xghx5tjlgng6vvm3sb3c` (`anioYMes`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rankingMensual`
--

LOCK TABLES `rankingMensual` WRITE;
/*!40000 ALTER TABLE `rankingMensual` DISABLE KEYS */;
INSERT INTO `rankingMensual` VALUES (1,'2026-10-10 17:45:55.265674','2026-10');
/*!40000 ALTER TABLE `rankingMensual` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Current Database: `notificaciones_service`
--

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `notificaciones_service` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */ /*!80016 DEFAULT ENCRYPTION='N' */;

USE `notificaciones_service`;

--
-- Table structure for table `estadoNotificacion`
--

DROP TABLE IF EXISTS `estadoNotificacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `estadoNotificacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `horaEstado` datetime(6) NOT NULL,
  `tipo` enum('COMPLETADA','FALLIDA','LEIDA','PENDIENTE') COLLATE utf8mb4_unicode_ci NOT NULL,
  `notificacion_id` bigint NOT NULL,
  `orden` int DEFAULT NULL,
  `detalle` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `FK8mtygbrpc6hdmg10n5sknxn9i` (`notificacion_id`),
  CONSTRAINT `FK8mtygbrpc6hdmg10n5sknxn9i` FOREIGN KEY (`notificacion_id`) REFERENCES `notificacion` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=69 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `estadoNotificacion`
--

LOCK TABLES `estadoNotificacion` WRITE;
/*!40000 ALTER TABLE `estadoNotificacion` DISABLE KEYS */;
INSERT INTO `estadoNotificacion` VALUES (1,'2026-10-10 02:04:46.276733','PENDIENTE',1,0,NULL),(2,'2026-10-10 02:04:46.276733','PENDIENTE',2,0,NULL),(3,'2026-10-10 02:04:46.276845','COMPLETADA',1,1,NULL),(4,'2026-10-10 02:04:46.276886','COMPLETADA',2,1,NULL),(5,'2026-10-10 02:04:46.323297','PENDIENTE',3,0,NULL),(6,'2026-10-10 02:04:46.318707','PENDIENTE',4,0,NULL),(7,'2026-10-10 02:04:46.323588','COMPLETADA',3,1,NULL),(8,'2026-10-10 02:04:46.325491','FALLIDA',4,1,NULL),(9,'2026-10-10 02:04:46.333352','PENDIENTE',5,0,NULL),(10,'2026-10-10 02:04:46.333378','COMPLETADA',5,1,NULL),(11,'2026-10-10 02:04:46.338078','PENDIENTE',6,0,NULL),(12,'2026-10-10 02:04:46.338274','FALLIDA',6,1,NULL),(13,'2026-10-10 02:04:46.342949','PENDIENTE',7,0,NULL),(14,'2026-10-10 02:04:46.342974','COMPLETADA',7,1,NULL),(15,'2026-10-10 02:04:46.346991','PENDIENTE',8,0,NULL),(16,'2026-10-10 02:04:46.347149','FALLIDA',8,1,NULL),(17,'2026-10-10 02:04:46.351036','PENDIENTE',9,0,NULL),(18,'2026-10-10 02:04:46.351061','COMPLETADA',9,1,NULL),(19,'2026-10-10 02:04:46.354886','PENDIENTE',10,0,NULL),(20,'2026-10-10 02:04:46.355023','FALLIDA',10,1,NULL),(21,'2026-10-10 02:42:05.316904','LEIDA',6,2,NULL),(22,'2026-10-10 02:42:16.578585','LEIDA',4,2,NULL),(23,'2026-10-10 02:45:15.697610','LEIDA',5,2,NULL),(24,'2026-10-10 07:03:38.859229','PENDIENTE',11,0,NULL),(25,'2026-10-10 07:03:38.859331','COMPLETADA',11,1,NULL),(26,'2026-10-10 07:03:38.872539','PENDIENTE',12,0,NULL),(27,'2026-10-10 07:03:38.872567','COMPLETADA',12,1,NULL),(28,'2026-10-10 07:03:38.884511','PENDIENTE',13,0,NULL),(29,'2026-10-10 07:03:38.887725','FALLIDA',13,1,NULL),(30,'2026-10-10 07:03:38.898098','PENDIENTE',14,0,NULL),(31,'2026-10-10 07:03:38.898132','COMPLETADA',14,1,NULL),(32,'2026-10-10 07:03:38.906732','PENDIENTE',15,0,NULL),(33,'2026-10-10 07:03:38.906969','FALLIDA',15,1,NULL),(34,'2026-10-10 07:03:38.916295','PENDIENTE',16,0,NULL),(35,'2026-10-10 07:03:38.916330','COMPLETADA',16,1,NULL),(36,'2026-10-10 07:03:38.924197','PENDIENTE',17,0,NULL),(37,'2026-10-10 07:03:38.924420','FALLIDA',17,1,NULL),(38,'2026-10-10 07:38:10.948476','PENDIENTE',18,0,NULL),(39,'2026-10-10 07:38:10.948506','COMPLETADA',18,1,NULL),(40,'2026-10-10 07:38:10.957049','PENDIENTE',19,0,NULL),(41,'2026-10-10 07:38:10.957075','COMPLETADA',19,1,NULL),(42,'2026-10-10 07:38:10.969137','PENDIENTE',20,0,NULL),(43,'2026-10-10 07:38:10.969788','FALLIDA',20,1,NULL),(44,'2026-10-10 07:39:58.089144','PENDIENTE',21,0,NULL),(45,'2026-10-10 07:39:58.089211','COMPLETADA',21,1,NULL),(46,'2026-10-10 07:39:58.102450','PENDIENTE',22,0,NULL),(47,'2026-10-10 07:39:58.103138','FALLIDA',22,1,NULL),(48,'2026-10-10 12:59:55.888575','LEIDA',2,2,NULL),(49,'2026-10-10 12:59:55.893677','LEIDA',3,2,NULL),(50,'2026-10-10 12:59:55.896174','LEIDA',11,2,NULL),(51,'2026-10-10 12:59:55.897058','LEIDA',12,2,NULL),(52,'2026-10-10 12:59:55.897976','LEIDA',18,2,NULL),(53,'2026-10-10 12:59:55.899088','LEIDA',19,2,NULL),(54,'2026-10-10 13:06:52.701611','PENDIENTE',23,0,NULL),(55,'2026-10-10 13:06:52.701687','COMPLETADA',23,1,NULL),(56,'2026-10-10 13:06:52.717092','PENDIENTE',24,0,NULL),(57,'2026-10-10 13:06:52.718612','FALLIDA',24,1,NULL),(58,'2026-10-10 13:10:13.890602','PENDIENTE',25,0,NULL),(59,'2026-10-10 13:10:13.890665','COMPLETADA',25,1,NULL),(60,'2026-10-10 13:10:13.917572','PENDIENTE',26,0,NULL),(61,'2026-10-10 13:10:13.918519','FALLIDA',26,1,NULL),(62,'2026-10-10 13:10:25.439048','PENDIENTE',27,0,NULL),(63,'2026-10-10 13:10:25.439118','COMPLETADA',27,1,NULL),(64,'2026-10-10 13:10:25.460824','PENDIENTE',28,0,NULL),(65,'2026-10-10 13:10:25.462082','FALLIDA',28,1,NULL),(66,'2026-10-10 13:21:52.282603','LEIDA',20,2,NULL),(67,'2026-10-10 13:23:09.417528','LEIDA',27,2,NULL),(68,'2026-10-10 13:35:07.117266','LEIDA',13,2,NULL);
/*!40000 ALTER TABLE `estadoNotificacion` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notificacion`
--

DROP TABLE IF EXISTS `notificacion`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notificacion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `destinatario` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `medio` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `mensaje` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `motivo` enum('CAMBIO_CATEGORIA','DONACION_ASIGNADA','DONANTE_INACTIVO','ENTREGA_EXITOSA','ENTREGA_FALLIDA','GENERAL','INVITACION','MISION_COMPLETADA','RUTA_INICIADA') COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `persona_id` bigint DEFAULT NULL,
  `tipoPersona` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `chk_medio` CHECK ((`medio` in (_utf8mb4'EMAIL',_utf8mb4'SMS',_utf8mb4'WHATSAPP',_utf8mb4'PLATAFORMA'))),
  CONSTRAINT `chk_tipoPersona` CHECK (((`tipoPersona` is null) or (`tipoPersona` in (_utf8mb4'DONANTE',_utf8mb4'ENTIDAD',_utf8mb4'ADMIN'))))
) ENGINE=InnoDB AUTO_INCREMENT=29 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notificacion`
--

LOCK TABLES `notificacion` WRITE;
/*!40000 ALTER TABLE `notificacion` DISABLE KEYS */;
INSERT INTO `notificacion` VALUES (1,'juanperez+distribuidora@gmail.com','EMAIL','¡Felicitaciones! Completaste la misión Manos a la Obra y ganaste la insignia Empuje. Podés verla en tus incentivos: http://localhost:8085/incentivos','MISION_COMPLETADA',2,'DONANTE'),(2,'juanperez@gmail.com','EMAIL','¡Buenas noticias! Tu donación ha sido asignada con éxito a la entidad: Comedor Los Girasoles','DONACION_ASIGNADA',1,'DONANTE'),(3,'juanperez@gmail.com','EMAIL','¡Felicitaciones! Completaste la misión Manos a la Obra y ganaste la insignia Empuje. Podés verla en tus incentivos: http://localhost:8085/incentivos','MISION_COMPLETADA',1,'DONANTE'),(4,'+541143000000','WHATSAPP','¡Tienen una nueva donación asignada! Los bienes están listos para cubrir la necesidad: Arroz para el almuerzo de martes y jueves','DONACION_ASIGNADA',1,'ENTIDAD'),(5,'juanperez@gmail.com','EMAIL','¡Buenas noticias! Tu donación ha sido asignada con éxito a la entidad: Comedor Los Girasoles','DONACION_ASIGNADA',1,'DONANTE'),(6,'+541143000000','WHATSAPP','¡Tienen una nueva donación asignada! Los bienes están listos para cubrir la necesidad: Sillas para el salón comedor','DONACION_ASIGNADA',1,'ENTIDAD'),(7,'juanperez+distribuidora@gmail.com','EMAIL','¡Buenas noticias! Tu donación ha sido asignada con éxito a la entidad: Merendero Los Peques','DONACION_ASIGNADA',2,'DONANTE'),(8,'+541143000001','WHATSAPP','¡Tienen una nueva donación asignada! Los bienes están listos para cubrir la necesidad: Leche para la merienda','DONACION_ASIGNADA',2,'ENTIDAD'),(9,'juanperez+distribuidora@gmail.com','EMAIL','¡Buenas noticias! Tu donación ha sido asignada con éxito a la entidad: Escuela N° 14','DONACION_ASIGNADA',2,'DONANTE'),(10,'+541143000002','WHATSAPP','¡Tienen una nueva donación asignada! Los bienes están listos para cubrir la necesidad: Útiles para el primer grado','DONACION_ASIGNADA',3,'ENTIDAD'),(11,'juanperez@gmail.com','EMAIL','¡Hola! Tu donación registrada el 2026-10-09 ya está en camino a la entidad beneficiaria.\n\nDetalle:\n- 50.0 KILOGRAMOS de Bien de categoría Alimentos\n\nSeguí la entrega en vivo: http://localhost:8085/seguir/fe453a7f-0be6-490a-952f-24b0e5f207aa','RUTA_INICIADA',1,'DONANTE'),(12,'juanperez@gmail.com','EMAIL','¡Hola! Tu donación registrada el 2026-10-09 ya está en camino a la entidad beneficiaria.\n\nDetalle:\n- 12.0 UNIDADES de Bien de categoría Mobiliario\n\nSeguí la entrega en vivo: http://localhost:8085/seguir/fe453a7f-0be6-490a-952f-24b0e5f207aa','RUTA_INICIADA',1,'DONANTE'),(13,'+541143000000','WHATSAPP','Estimados miembros de Comedor Los Girasoles,\n\nLes informamos que un transporte ha iniciado su ruta y se dirige hacia su sede con nuevas donaciones.\nSigan la entrega en vivo: http://localhost:8085/seguir/fe453a7f-0be6-490a-952f-24b0e5f207aa','RUTA_INICIADA',1,'ENTIDAD'),(14,'juanperez+distribuidora@gmail.com','EMAIL','¡Hola! Tu donación registrada el 2026-10-09 ya está en camino a la entidad beneficiaria.\n\nDetalle:\n- 40.0 LITROS de Bien de categoría Alimentos\n\nSeguí la entrega en vivo: http://localhost:8085/seguir/a967bb2c-b08b-4680-a868-4e47203e73a4','RUTA_INICIADA',2,'DONANTE'),(15,'+541143000001','WHATSAPP','Estimados miembros de Merendero Los Peques,\n\nLes informamos que un transporte ha iniciado su ruta y se dirige hacia su sede con nuevas donaciones.\nSigan la entrega en vivo: http://localhost:8085/seguir/a967bb2c-b08b-4680-a868-4e47203e73a4','RUTA_INICIADA',2,'ENTIDAD'),(16,'juanperez+distribuidora@gmail.com','EMAIL','¡Hola! Tu donación registrada el 2026-10-09 ya está en camino a la entidad beneficiaria.\n\nDetalle:\n- 80.0 UNIDADES de Bien de categoría Educación\n\nSeguí la entrega en vivo: http://localhost:8085/seguir/85d59f97-e488-4c46-8e77-18f8b2b01aca','RUTA_INICIADA',2,'DONANTE'),(17,'+541143000002','WHATSAPP','Estimados miembros de Escuela N° 14,\n\nLes informamos que un transporte ha iniciado su ruta y se dirige hacia su sede con nuevas donaciones.\nSigan la entrega en vivo: http://localhost:8085/seguir/85d59f97-e488-4c46-8e77-18f8b2b01aca','RUTA_INICIADA',3,'ENTIDAD'),(18,'juanperez@gmail.com','EMAIL','¡Excelente noticia! Tu donación registrada el 2026-10-09 ha sido entregada con éxito a la entidad.\n\n--- COMPROBANTE DE ENTREGA ---\nFecha: 2026-10-10\nHora: 04:38:10.919955\nTransporte: AE 123 CD\n------------------------------\n¡Gracias por tu compromiso!','ENTREGA_EXITOSA',1,'DONANTE'),(19,'juanperez@gmail.com','EMAIL','¡Excelente noticia! Tu donación registrada el 2026-10-09 ha sido entregada con éxito a la entidad.\n\n--- COMPROBANTE DE ENTREGA ---\nFecha: 2026-10-10\nHora: 04:38:10.919955\nTransporte: AE 123 CD\n------------------------------\n¡Gracias por tu compromiso!','ENTREGA_EXITOSA',1,'DONANTE'),(20,'+541143000000','WHATSAPP','Estimados miembros de Comedor Los Girasoles:\n\nSe ha registrado exitosamente la recepción de las donaciones en sus instalaciones.\n\n--- COMPROBANTE DE RECEPCIÓN ---\nFecha: 2026-10-10\nHora: 04:38:10.919955\nTransporte responsable: AE 123 CD\n--------------------------------\nEl estado de la donación ha sido actualizado en el sistema.','ENTREGA_EXITOSA',1,'ENTIDAD'),(21,'juanperez+distribuidora@gmail.com','EMAIL','Hola. Lamentamos informarte que la entrega de tu donación del 2026-10-09 no pudo concretarse.\nMotivo reportado: La entidad estaba cerrada: Llegamos a las 16 y el merendero tenía la persiana baja.\n\nEl caso está siendo revisado por el equipo de administración.\nAgradecemos tu comprensión y apoyo constante.','ENTREGA_FALLIDA',2,'DONANTE'),(22,'+541143000001','WHATSAPP','Estimados miembros de Merendero Los Peques:\n\nLes informamos que el transporte designado no ha podido concretar la entrega de las donaciones.\nMotivo registrado: La entidad estaba cerrada: Llegamos a las 16 y el merendero tenía la persiana baja.\n\nEl caso está siendo revisado por el equipo de administración.\nNos mantendremos en contacto ante cualquier novedad.','ENTREGA_FALLIDA',2,'ENTIDAD'),(23,'juanperez@gmail.com','EMAIL','¡Buenas noticias! Tu donación ha sido asignada con éxito a la entidad: Merendero Los Peques','DONACION_ASIGNADA',1,'DONANTE'),(24,'+541143000001','WHATSAPP','¡Tienen una nueva donación asignada! Los bienes están listos para cubrir la necesidad: Leche para la merienda','DONACION_ASIGNADA',2,'ENTIDAD'),(25,'juanperez+distribuidora@gmail.com','EMAIL','Hola. Lamentamos informarte que la entrega de tu donación del 2026-10-09 no pudo concretarse.\nMotivo reportado: La entidad estaba cerrada: La escuela cerró antes por una jornada institucional.\n\nEl caso está siendo revisado por el equipo de administración.\nAgradecemos tu comprensión y apoyo constante.','ENTREGA_FALLIDA',2,'DONANTE'),(26,'+541143000002','WHATSAPP','Estimados miembros de Escuela N° 14:\n\nLes informamos que el transporte designado no ha podido concretar la entrega de las donaciones.\nMotivo registrado: La entidad estaba cerrada: La escuela cerró antes por una jornada institucional.\n\nEl caso está siendo revisado por el equipo de administración.\nNos mantendremos en contacto ante cualquier novedad.','ENTREGA_FALLIDA',3,'ENTIDAD'),(27,'juanperez@gmail.com','EMAIL','¡Hola! Tu donación registrada el 2026-10-10 ya está en camino a la entidad beneficiaria.\n\nDetalle:\n- 20.0 LITROS de Bien de categoría Alimentos\n\nSeguí la entrega en vivo: http://localhost:8085/seguir/279fd0d7-067b-4930-b8da-8f6829b34efc','RUTA_INICIADA',1,'DONANTE'),(28,'+541143000001','WHATSAPP','Estimados miembros de Merendero Los Peques,\n\nLes informamos que un transporte ha iniciado su ruta y se dirige hacia su sede con nuevas donaciones.\nSigan la entrega en vivo: http://localhost:8085/seguir/279fd0d7-067b-4930-b8da-8f6829b34efc','RUTA_INICIADA',2,'ENTIDAD');
/*!40000 ALTER TABLE `notificacion` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-10-11  4:53:18
