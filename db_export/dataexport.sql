-- Virtual Bookshelf: database export (schema for every table + the book catalogue).
--
-- Contains: all table definitions, and the data of
--   roles, author, genres, book, books_author, genres_in_books
-- Does NOT contain user accounts, reading progress, reviews or replies (user, user_role, user_book,
-- feedback, review_reply are created empty). Register again after importing; the admin account is
-- created by the app on startup from application-local.properties.
--
-- Import (replaces these tables if they already exist):
--   mysql -u root -p < db_export/dataexport.sql

CREATE DATABASE IF NOT EXISTS `virtual_bookshelf`;
USE `virtual_bookshelf`;

-- MySQL dump 10.13  Distrib 26.7.0, for macos26.6 (arm64)
--
-- Host: localhost    Database: virtual_bookshelf
-- ------------------------------------------------------
-- Server version	26.7.0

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
-- Table structure for table `author`
--

DROP TABLE IF EXISTS `author`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `author` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(250) DEFAULT NULL,
  `description` text,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_author_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=47 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `book`
--

DROP TABLE IF EXISTS `book`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `book` (
  `id` int NOT NULL AUTO_INCREMENT,
  `book_title` varchar(100) DEFAULT NULL,
  `description` text,
  `rating` float DEFAULT NULL,
  `number_of_ratings` int DEFAULT NULL,
  `image_url` varchar(255) DEFAULT NULL,
  `pages` int DEFAULT NULL,
  `year` int DEFAULT NULL,
  `language` varchar(70) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=94 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `books_author`
--

DROP TABLE IF EXISTS `books_author`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `books_author` (
  `author_id` int NOT NULL,
  `book_id` int NOT NULL,
  PRIMARY KEY (`author_id`,`book_id`),
  KEY `book_id` (`book_id`),
  CONSTRAINT `books_author_ibfk_1` FOREIGN KEY (`author_id`) REFERENCES `author` (`id`),
  CONSTRAINT `books_author_ibfk_2` FOREIGN KEY (`book_id`) REFERENCES `book` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `feedback`
--

DROP TABLE IF EXISTS `feedback`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `feedback` (
  `user_id` int NOT NULL,
  `book_id` int NOT NULL,
  `rating` int DEFAULT NULL,
  `comment` varchar(255) DEFAULT NULL,
  `date` date DEFAULT NULL,
  PRIMARY KEY (`user_id`,`book_id`),
  KEY `book_id` (`book_id`),
  CONSTRAINT `feedback_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `feedback_ibfk_2` FOREIGN KEY (`book_id`) REFERENCES `book` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `genres`
--

DROP TABLE IF EXISTS `genres`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `genres` (
  `id` int NOT NULL AUTO_INCREMENT,
  `type` varchar(250) DEFAULT NULL,
  `description` text,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_genres_type` (`type`)
) ENGINE=InnoDB AUTO_INCREMENT=19 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `genres_in_books`
--

DROP TABLE IF EXISTS `genres_in_books`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `genres_in_books` (
  `genre_id` int NOT NULL,
  `book_id` int NOT NULL,
  PRIMARY KEY (`genre_id`,`book_id`),
  KEY `book_id` (`book_id`),
  CONSTRAINT `genres_in_books_ibfk_1` FOREIGN KEY (`genre_id`) REFERENCES `genres` (`id`),
  CONSTRAINT `genres_in_books_ibfk_2` FOREIGN KEY (`book_id`) REFERENCES `book` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `review_reply`
--

DROP TABLE IF EXISTS `review_reply`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `review_reply` (
  `id` int NOT NULL AUTO_INCREMENT,
  `review_user_id` int NOT NULL,
  `review_book_id` int NOT NULL,
  `user_id` int NOT NULL,
  `text` varchar(1000) NOT NULL,
  `created_at` datetime NOT NULL,
  `edited_at` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `review` (`review_user_id`,`review_book_id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `review_reply_ibfk_1` FOREIGN KEY (`review_user_id`, `review_book_id`) REFERENCES `feedback` (`user_id`, `book_id`) ON DELETE CASCADE,
  CONSTRAINT `review_reply_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `roles`
--

DROP TABLE IF EXISTS `roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roles` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_roles_name` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `user`
--

DROP TABLE IF EXISTS `user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(45) DEFAULT NULL,
  `last_name` varchar(45) DEFAULT NULL,
  `email` varchar(45) DEFAULT NULL,
  `password` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_user_email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `user_book`
--

DROP TABLE IF EXISTS `user_book`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_book` (
  `user_id` int NOT NULL,
  `book_id` int NOT NULL,
  `progress_pages` int DEFAULT NULL,
  `book_state` tinyint DEFAULT NULL,
  PRIMARY KEY (`user_id`,`book_id`),
  KEY `book_id` (`book_id`),
  CONSTRAINT `user_book_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `user_book_ibfk_2` FOREIGN KEY (`book_id`) REFERENCES `book` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `user_role`
--

DROP TABLE IF EXISTS `user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_role` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int DEFAULT NULL,
  `role_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  KEY `role_id` (`role_id`),
  CONSTRAINT `user_role_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
  CONSTRAINT `user_role_ibfk_2` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed
-- MySQL dump 10.13  Distrib 26.7.0, for macos26.6 (arm64)
--
-- Host: localhost    Database: virtual_bookshelf
-- ------------------------------------------------------
-- Server version	26.7.0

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
-- Dumping data for table `roles`
--

LOCK TABLES `roles` WRITE;
/*!40000 ALTER TABLE `roles` DISABLE KEYS */;
INSERT INTO `roles` VALUES (2,'ROLE_ADMIN');
INSERT INTO `roles` VALUES (1,'ROLE_USER');
/*!40000 ALTER TABLE `roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `author`
--

LOCK TABLES `author` WRITE;
/*!40000 ALTER TABLE `author` DISABLE KEYS */;
INSERT INTO `author` VALUES (1,'Dan Brown','Dan Brown is the author of numerous #1 bestselling novels, including The Da Vinci Code, which has become one of the best selling novels of all time as well as the subject of intellectual debate among readers and scholars. Brown’s novels are published in 52 languages around the world with 200 million copies in print. \r\nIn 2005, Brown was named one of the 100 Most Influential People in the World by TIME Magazine, whose editors credited him with “keeping the publishing industry afloat; renewed interest in Leonardo da Vinci and early Christian history; spiking tourism to Paris and Rome; a growing membership in secret societies; the ire of Cardinals in Rome; eight books denying the claims of the novel and seven guides to read along with it; a flood of historical thrillers; and a major motion picture franchise.”');
INSERT INTO `author` VALUES (2,'Veronica Roth','Veronica Roth is the #1 New York Times best-selling author of the Divergent series (Divergent, Insurgent, Allegiant, and Four: A Divergent Collection), the Carve the Mark duology (Carve the Mark, the Fates Divide), The End and Other Beginnings collection of short fiction, and many short stories and essays. Her first book for adult audiences, Chosen Ones, is out now. She lives in Chicago.');
INSERT INTO `author` VALUES (3,'James Patterson','James Patterson is the world’s bestselling author and most trusted storyteller. He has created more enduring fictional characters than any other novelist writing today, with his Alex Cross, Michael Bennett, Women’s Murder Club, Private, NYPD Red, Daniel X, Maximum Ride, and Middle School series. He has sold over 380 million books worldwide and currently holds the Guinness World Record for the most #1 New York Times bestsellers. In addition to writing the thriller novels for which he is best known, among them The President Is Missing with President Bill Clinton, Patterson also writes fiction for young readers of all ages, including the Max Einstein series, produced in partnership with the Albert Einstein Estate. He is also the first author to have #1 new titles simultaneously on the New York Times adult and children’s bestseller lists.');
INSERT INTO `author` VALUES (4,'Brianna Wiest','Brianna Wiest is an American writer and poet. She is best known for her prolific work on emotional intelligence. Wiest graduated from Elizabethtown College. Her published works include the books 101 Essays to Change the Way You Think, The Truth About Everything, and The Human Element, all of which are composed of essays that she wrote for the Thought Catalog website. She also has a poetry book Salt Water published by TC Books.');
INSERT INTO `author` VALUES (5,'George R.R. Martin','George Raymond Richard Martin, also known as GRRM, is an American novelist and short story writer, screenwriter, and television producer. He is the author of the series of epic fantasy novels A Song of Ice and Fire, which was adapted into the Emmy Award-winning HBO series Game of Thrones. In 2005, Lev Grossman of Time called Martin \"the American Tolkien\",[4] and in 2011, he was included on the annual Time 100 list of the most influential people in the world.');
INSERT INTO `author` VALUES (6,'Cassandra Clare','Cassandra Clare was born overseas and spent her early years traveling around the world with her family and several trunks of fantasy books. Cassandra worked for several years as an entertainment journalist for the Hollywood Reporter before turning her attention to fiction. She is the author of City of Bones, the first book in the Mortal Instruments trilogy and a New York Times bestseller. Cassandra lives with her fiance and their two cats in Massachusetts.');
INSERT INTO `author` VALUES (7,'Eckhart Tolle','Eckhart Tolle is a teacher, author, and entrepreneur. He is a German-born resident of Canada best known as the author of The Power of Now and A New Earth: Awakening to Your Life\'s Purpose. Tolle does not identify with any specific religion, but he has been influenced by multiple spiritual works.');
INSERT INTO `author` VALUES (8,'Paulo Coelho','The Brazilian author PAULO COELHO was born in 1947 in the city of Rio de Janeiro. Before dedicating his life completely to literature, he worked as theatre director and actor, lyricist and journalist. Indeed Paulo Coelho is a firm believer of Internet as a new media and is the first Best-selling author to actively support online free distribution of his work.');
INSERT INTO `author` VALUES (9,'John Grogan','John Grogan has spent more than 25 years as a newspaper journalist. Previously he worked as a reporter, bureau chief, and columnist at newspaper in Michigan and Florida. He is also the former editor on chief of Rodale\'s Organic Gardening magazine. His work has won numerous awards, including the National Press Club\'s Consumer Journalism Award. His first book, Marley & Me, is a number one international bestseller that was as a major motion picture on 2008. His second book is The Longest Trip Home. John lives in Pennsylvania with his wife, Jenny, and their three children. ');
INSERT INTO `author` VALUES (10,'Colleen Hoover','International and #1 New York Times bestselling author of romance, YA, thriller, women\'s fiction and paranormal romance. She lives in Texas with her husband and their three boys. She is the founder of The Bookworm Box, a non-profit book subscription service and bookstore in Sulphur Springs, Texas.');
INSERT INTO `author` VALUES (11,'Jeffery Deaver','#1 international bestselling author of over thirty novels and three collections of short stories. His books are sold in 150 countries and translated into 25 languages. His first novel featuring Lincoln Rhyme, The Bone Collector, was made into a major motion picture starring Denzel Washington and Angelina Jolie. He\'s received or been shortlisted for a number of awards around the world.');
INSERT INTO `author` VALUES (12,'Andy Weir','ANDY WEIR built a career as a software engineer until the success of his first published novel, THE MARTIAN, allowed him to live out his dream of writing fulltime. He is a lifelong space nerd and a devoted hobbyist of subjects such as relativistic physics, orbital mechanics, and the history of manned spaceflight. He also mixes a mean cocktail. He lives in California. Andy’s next book, ARTEMIS, is available now.');
INSERT INTO `author` VALUES (13,'James Dashner','James is the author of THE MAZE RUNNER trilogy and THE 13TH REALITY series. He also published a series (beginning with A DOOR IN THE WOODS) with a small publisher several years ago. He lives and writes in the Rocky Mountains.');
INSERT INTO `author` VALUES (14,'Suzanne Collins','Since 1991, Suzanne Collins has been busy writing for children’s television. She has worked on the staffs of several Nickelodeon shows, including the Emmy-nominated hit Clarissa Explains it All and The Mystery Files of Shelby Woo. For preschool viewers, she penned multiple stories for the Emmy-nominated Little Bear and Oswald. She also co-wrote the critically acclaimed Rankin/Bass Christmas special, Santa, Baby! Most recently she was the Head Writer for Scholastic Entertainment’s Clifford’s Puppy Days. The books she is most successful for in teenage eyes are The Hunger Games, Catching Fire and Mockingjay. These books have won several awards, including the GA Peach Award.');
INSERT INTO `author` VALUES (15,'Alex Michaelides','Alex Michaelides was born and raised in Cyprus. He has an M.A. in English literature from Trinity College, Cambridge University, and an M.A. in screenwriting from the American Film Institute in Los Angeles. The Silent Patient was his first novel and was the biggest-selling debut in the world in 2019. It spent more than a year on the New York Times bestseller list and sold in a record-breaking forty-nine countries. Alex lives in London.');
INSERT INTO `author` VALUES (16,'Agatha Christie','Agatha Christie also wrote romance novels under the pseudonym Mary Westmacott, and was occasionally published under the name Agatha Christie Mallowan. Agatha Christie is the best-selling author of all time. She wrote 66 crime novels and story collections, fourteen plays, and six novels under a pseudonym in Romance. Her books have sold over a billion copies in the English language and a billion in translation. According to Index Translationum, she remains the most-translated individual author, having been translated into at least 103 languages. She is the creator of two of the most enduring figures in crime literature-Hercule Poirot and Miss Jane Marple-and author of The Mousetrap, the longest-running play in the history of modern theatre.');
INSERT INTO `author` VALUES (17,'Stephen King','Stephen Edwin King was born the second son of Donald and Nellie Ruth Pillsbury King. After his father left them when Stephen was two, he and his older brother, David, were raised by his mother. Parts of his childhood were spent in Fort Wayne, Indiana, where his father\'s family was at the time, and in Stratford, Connecticut. When Stephen was eleven, his mother brought her children back to Durham, Maine, for good. Her parents, Guy and Nellie Pillsbury, had become incapacitated with old age, and Ruth King was persuaded by her sisters to take over the physical care of them. Other family members provided a small house in Durham and financial support. After Stephen\'s grandparents passed away, Mrs. King found work in the kitchens of Pineland, a nearby residential facility for the mentally challenged.');
INSERT INTO `author` VALUES (18,'Ryan Douglass','Ryan Douglass was born and raised in Atlanta, where he currently resides, cooking pasta and playing records. He enjoys wood wick candles, falling asleep on airplanes, and advocating for stronger media representation for queer Black people.');
INSERT INTO `author` VALUES (19,'Erin A. Craig','New York Times bestselling author Erin A. Craig has always loved telling stories. After getting her B.F.A. from the University of Michigan, in Theatre Design and Production, she stage managed tragic operas with hunchbacks, séances, and murderous clowns, then decided she wanted to write books that were just as spooky. An avid reader, decent embroiderer, rabid basketball fan, and collector of typewriters, Erin makes her home in West Michigan with her husband and daughter.');
INSERT INTO `author` VALUES (20,'Mark Edwards','Mark Edwards writes psychological thrillers in which scary things happen to ordinary people. Mark has sold over 3.5 million books since his first solo novel, The Magpies, was published in 2013 and has topped the bestseller lists numerous times. His other novels include Follow You Home, Here To Stay and The House Guest. He has also published six books co-authored with Louise Voss. His latest book is The Hollows, published in July 2021.');
INSERT INTO `author` VALUES (21,'Erica Waters','Erica Waters writes YA contemporary fantasy with a Southern Gothic feel. She\'s originally from the pine woods of rural Florida but has made her home in Nashville, TN, where she\'s learned to love bluegrass and has even starting learning banjo. Her best friends are two scruffy little rescue dogs named Nutmeg and Luna. GHOST WOOD SONG is her debut novel.');
INSERT INTO `author` VALUES (22,'Ronald Malfi','Ronald Malfi is an award-winning author of many novels and novellas in the horror, mystery, and thriller genres. In 2011, his novel, Floating Staircase, was nominated for a Bram Stoker Award for best novel by the Horror Writers Association, and also won a gold IPPY award. His most recent novel, Come with Me (2021), about a man who learns a dark secret about his wife after she\'s killed, has received stellar reviews, including a starred review from BookPage, and Publishers Weekly has said, \"Malfi impresses in this taut, supernaturally tinged mystery... and sticks the landing with a powerful denouement. There’s plenty here to enjoy.\" The book is currently in development for a television series.');
INSERT INTO `author` VALUES (23,'Daphne du Maurier','If Daphne du Maurier had written only Rebecca, she would still be one of the great shapers of popular culture and the modern imagination. Few writers have created more magical and mysterious places than Jamaica Inn and Manderley, buildings invested with a rich character that gives them a memorable life of their own.In many ways the life of Daphne du Maurier resembles a fairy tale. Born into a family with a rich artistic and historical background, the daughter of a famous actor-manager, she was indulged as a child and grew up enjoying enormous freedom from financial and parental restraint. She spent her youth sailing boats, travelling on the Continent with friends, and writing stories');
INSERT INTO `author` VALUES (24,'Grady Hendrix','Grady Hendrix is the author of the novels Horrorstör, about a haunted IKEA, and My Best Friend\'s Exorcism, which is like Beaches meets The Exorcist, only it\'s set in the Eighties. He\'s also the author of We Sold Our Souls, The Southern Book Club\'s Guide to Slaying Vampires, and the upcoming (July 13!) Final Girl Support Group!');
INSERT INTO `author` VALUES (25,'Shari Lapena','Shari Lapena is a Canadian novelist. She is best known for her 2016 thriller novel The Couple Next Door, which was a bestseller both in Canada and internationally. Lapena, a lawyer and English teacher before beginning her writing career, published her debut novel Things Go Flying in 2008.');
INSERT INTO `author` VALUES (26,'Linsey Miller','Originally from Arkansas, Linsey has previously worked as a crime lab intern, neuroscience lab assistant, and pharmacy technician. She now holds an MFA in fiction and is the author of the Mask of Shadows duology, Belle Révolte, The Game, What We Devour, and the upcoming Disney Princes YA books for Eric and Phillip. She can be found writing about science and magic anywhere there is coffee.');
INSERT INTO `author` VALUES (27,'Anna Carey','Anna Carey has been a gift wrapper, face painter, nanny, horrific cocktail waitress, sofa saleswoman and children\'s book editor. She graduated from New York University and has an MFA in fiction from Brooklyn College. She currently lives in Los Angeles, where she can be found writing, reading, and referencing 90s pop culture.');
INSERT INTO `author` VALUES (28,'A.R. Torre','Alessandra Torre (AR Torre) is an award-winning New York Times bestselling author of twenty-five romance and suspense novels. In addition to writing, she is the creator of Alessandra Torre Ink - an online community of over 40,000 published and aspiring authors.');
INSERT INTO `author` VALUES (29,'Holly Black','Holly Black is the #1 New York Times bestselling author of over thirty fantasy novels for kids and teens. She has been a finalist for an Eisner Award and the Lodestar Award, and the recipient of the Mythopoeic Award, a Nebula, and a Newbery Honor. Her books have been translated into 32 languages worldwide and adapted for film. She currently lives in New England with her husband and son in a house with a secret library.');
INSERT INTO `author` VALUES (30,'Leigh Bardugo','Leigh Bardugo is a #1 New York Times bestselling author of fantasy novels and the creator of the Grishaverse (now a Netflix original series) which spans the Shadow and Bone Trilogy, the Six of Crows Duology, the King of Scars Duology, and The Language of Thorns—with more to come. Her short stories can be found in multiple anthologies, including the Best American Science Fiction & Fantasy. Her other works include Wonder Woman: Warbringer and Ninth House (Goodreads Choice Winner for Best Fantasy 2019) which is being developed for television by Amazon Studios. Leigh grew up in Southern California and graduated from Yale University. These days she lives and writes in Los Angeles.');
INSERT INTO `author` VALUES (31,'Jennifer Estep','Jennifer Estep is a New York Times, USA Today, and international bestselling author, prowling the streets of her imagination in search of her next fantasy idea. She has written more than 40 books, along with numerous novellas and stories.');
INSERT INTO `author` VALUES (32,'Paul Kalanithi','Paul Kalanithi, M.D., was a neurosurgeon and writer. Paul grew up in Kingman, Arizona, before attending Stanford University, from which he graduated in 2000 with a B.A. and M.A. in English Literature and a B.A. in Human Biology. He earned an M.Phil in History and Philosophy of Science and Medicine from the University of Cambridge before attending medical school. In 2007, Paul graduated cum-laude from the Yale School of Medicine, winning the Lewis H. Nahum Prize for outstanding research and membership in the Alpha Omega Alpha medical honor society. He returned to Stanford for residency training in Neurological Surgery and a postdoctoral fellowship in neuroscience, during which he authored over twenty scientific publications and received the American Academy of Neurological Surgery’s highest award for research.');
INSERT INTO `author` VALUES (33,'Edith Eger','Edith Eva Eger born to Hungarian Jewish parents, is a psychologist practicing in the United States. She is a Holocaust survivor and a specialist in the treatment of post-traumatic stress disorder. Her memoirs entitled The Choice - Embrace the Possible, published in 2017, became an international bestseller. Her second book, titled The Gift - 12 Lessons to Save Your Life was published in September 2020.');
INSERT INTO `author` VALUES (34,'Fredrik Backman','Fredrik Backman is the #1 New York Times bestselling author of A Man Called Ove (soon to be a major motion picture starring Tom Hanks), My Grandmother Asked Me to Tell You She’s Sorry, Britt-Marie Was Here, Beartown, Us Against You, as well as two novellas, And Every Morning the Way Home Gets Longer and Longer and The Deal of a Lifetime. Things My Son Needs to Know About the World, his first work of non-fiction, will be released in the US in May 2019. His books are published in more than forty countries. He lives in Stockholm, Sweden, with his wife and two children.');
INSERT INTO `author` VALUES (35,'Yuval Noah Harari','Professor Harari was born in Haifa, Israel, to Lebanese parents in 1976. He received his Ph.D. from the University of Oxford in 2002, and is now a lecturer at the Department of History, the Hebrew University of Jerusalem.He specialized in World History, medieval history and military history. His current research focuses on macro-historical questions: What is the relation between history and biology? What is the essential difference between Homo sapiens and other animals? Is there justice in history? Does history have a direction? Did people become happier as history unfolded?');
INSERT INTO `author` VALUES (36,'Stephen Hawking','Stephen William Hawking was born on 8 January 1942 in Oxford, England. His parents\' house was in north London, but during the second world war Oxford was considered a safer place to have babies. When he was eight, his family moved to St Albans, a town about 20 miles north of London. At eleven Stephen went to St Albans School, and then on to University College, Oxford, his father\'s old college. Stephen wanted to do Mathematics, although his father would have preferred medicine. Mathematics was not available at University College, so he did Physics instead. After three years and not very much work he was awarded a first class honours degree in Natural Science.');
INSERT INTO `author` VALUES (37,'Bill Bryson','William McGuire \"Bill\" Bryson, OBE, FRS was born in Des Moines, Iowa, in 1951. He settled in England in 1977, and worked in journalism until he became a full time writer. He lived for many years with his English wife and four children in North Yorkshire. He and his family then moved to New Hampshire in America for a few years, but they have now returned to live in the UK.');
INSERT INTO `author` VALUES (38,'Fred Burton','Fred Burton is a former police officer,  special agent and New York Times best-selling author.  He\'s served on the front lines of high-profile investigations like the hunt for and arrest of Ramzi Yousef, the mastermind behind the first World Trade Center bombing; the 1988 plane crash of PAK-1 that killed U.S. Ambassador Arnold Raphel and Pakistani President Muhammad Zia-ul-Haq; and the search for Americans kidnapped by Hezbollah in Beirut, Lebanon. His best-selling books include his personal memoir GHOST: Confessions of a Counterterrorism Agent,  Chasing Shadows: A Special Agent\'s Lifelong Hunt to Bring a Cold War Assassin to Justice, Under Fire: The Untold Story of the Attack in Benghazi and his fourth book, Beirut Rules: The Murder of a CIA Station Chief and Hezbollah’s War Against America.');
INSERT INTO `author` VALUES (40,'Kathryn Stockett','Kathryn Stockett was born and raised in Jackson, Mississippi. After studying English and creative writing at the University of Alabama, she worked in magazine publishing in New York. Her debut novel, The Help, became a #1 New York Times bestseller and was adapted into an award-winning film. The Calamity Club is her second novel.');
INSERT INTO `author` VALUES (41,'Rebecca Yarros','Rebecca Yarros is the #1 New York Times bestselling author of more than twenty novels, including Fourth Wing and Iron Flame in the Empyrean series and The Things We Leave Unfinished. Known for blending romance with high stakes, from military life to dragon riders, she lives in Colorado with her family.');
INSERT INTO `author` VALUES (44,'Fyodor Dostoyevsky','Fyodor Dostoyevsky (1821–1881) was a Russian novelist, short-story writer and essayist, regarded as one of the greatest writers in world literature. Arrested in 1849 for his part in a radical circle, he faced a mock execution and spent four years in a Siberian prison camp. His novels, including Notes from Underground, Crime and Punishment, The Idiot, Demons and The Brothers Karamazov, explore guilt, faith, freedom and the human mind.');
INSERT INTO `author` VALUES (45,'Neil Gaiman','An English author of dark fantasy, horror, and graphic novels. He first gained acclaim for his groundbreaking comic series The Sandman before writing acclaimed novels like American Gods, Coraline, and The Ocean at the End of the Lane. Known for weaving folklore and mythology into modern settings, many of his works have been adapted into major films and television series.');
INSERT INTO `author` VALUES (46,'Terry Pratchett','An English humorist and fantasy author best known for his sprawling, satirical Discworld series, which spans 41 novels. Starting out as a journalist and press officer, he became one of the UK\'s best-selling writers of the 1990s and was knighted for services to literature in 2009. His writing is celebrated for blending sharp social commentary with slapstick wit and deep empathy.');
/*!40000 ALTER TABLE `author` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `genres`
--

LOCK TABLES `genres` WRITE;
/*!40000 ALTER TABLE `genres` DISABLE KEYS */;
INSERT INTO `genres` VALUES (1,'History','History is one of the three main genres in Western theatre alongside tragedy and comedy, although it originated, in its modern form, thousands of years later than the other primary genres. For this reason, it is often treated as a subset of tragedy. A play in this genre is known as a history play and is based on a historical narrative, often set in the medieval or early modern past. History emerged as a distinct genre from tragedy in Renaissance England.It is a field of research which uses a narrative to examine and analyse the sequence of events, and it sometimes attempts to investigate objectively the patterns of cause and effect that determine events.');
INSERT INTO `genres` VALUES (2,'Mystery','Mystery fiction is a loosely-defined term that is often used as a synonym of detective fiction — in other words a novel or short story in which a detective (either professional or amateur) solves a crime. The term \"mystery fiction\" may sometimes be limited to the subset of detective stories in which the emphasis is on the puzzle element and its logical solution (cf. whodunit), as a contrast to hardboiled detective stories which focus on action and gritty realism. However, in more general usage \"mystery\" may be used to describe any form of crime fiction, even if there is no mystery to be solved. For example, the Mystery Writers of America describes itself as \"the premier organization for mystery writers, professionals allied to the crime writing field, aspiring crime writers, and those who are devoted to the genre\".');
INSERT INTO `genres` VALUES (3,'Psychology',' Books in the psychology nonfiction genre are about the applied discipline that involves the scientific study of mental function and behaviors. The books in this genre deal with the science of understanding individuals’ mind functions in an attempt to benefit society. They attempt to tackle the understanding of the inner mind and apply treatments to improve roles of social, behavioral, and cognitive health.');
INSERT INTO `genres` VALUES (4,'Romance','According to the Romance Writers of America, \"Two basic elements comprise every romance novel: a central love story and an emotionally-satisfying and optimistic ending.\" Both the conflict and the climax of the novel should be directly related to that core theme of developing a romantic relationship, although the novel can also contain subplots that do not specifically relate to the main characters\' romantic love. Other definitions of a romance novel may be broader, including other plots and endings or more than two people, or narrower, restricting the types of romances or conflicts.');
INSERT INTO `genres` VALUES (5,'Self-Help','Self-help, or self-improvement, is a self-guided improvement—economically, intellectually, or emotionally—often with a substantial psychological basis. Many different self-help groupings exist and each has its own focus, techniques, associated beliefs, proponents and in some cases, leaders. \"Self-help culture, particularly Twelve-Step culture, has provided some of our most robust new language: recovery, dysfunctional families, and codependency.');
INSERT INTO `genres` VALUES (6,'Spirituality','Book in the spirituality nonfiction genre are about the belief and processes of personal transformation involved with believing in a power greater than one’s self, over the universe. The books in this genre involve techniques and journeys about finding and believing in something beyond one’s self, and becoming linked with something bigger (a god or deity). They don’t necessarily have to do with religion, because spirituality is often separated from (but sometimes connected with) religion in that it’s based on subjective experience and psychological growth.');
INSERT INTO `genres` VALUES (7,'Thriller','Thrillers are characterized by fast pacing, frequent action, and resourceful heroes who must thwart the plans of more-powerful and better-equipped villains. Literary devices such as suspense, red herrings and cliffhangers are used extensively. Thrillers often overlap with mystery stories, but are distinguished by the structure of their plots. In a thriller, the hero must thwart the plans of an enemy, rather than uncover a crime that has already happened. Thrillers also occur on a much grander scale: the crimes that must be prevented are serial or mass murder, terrorism, assassination, or the overthrow of governments. Jeopardy and violent confrontations are standard plot elements. While a mystery climaxes when the mystery is solved, a thriller climaxes when the hero finally defeats the villain, saving his own life and often the lives of others.');
INSERT INTO `genres` VALUES (8,'Young Adult','Young-adult fiction, whether in the form of novels or short stories, has distinct attributes that distinguish it from the other age categories of fiction. The vast majority of YA stories portray an adolescent as the protagonist, rather than an adult or a child. The subject matter and story lines are typically consistent with the age and experience of the main character, but beyond that YA stories span the entire spectrum of fiction genres. The settings of YA stories are limited only by the imagination and skill of the author. Themes in YA stories often focus on the challenges of youth, so much so that the entire age category is sometimes referred to as problem novels or coming of age novel. ');
INSERT INTO `genres` VALUES (9,'Drama','The drama genre is strongly based in a character, or characters, that are in conflict at a crucial moment in their lives. Most dramas revolve around families and often have tragic or painful resolutions. Drama depends a lot on realistic characters dealing with emotional themes, such as: alcoholism, drug addiction, infidelity, morals, racism, religion, intolerance, sexuality, poverty, class issues, violence, and corruption (society or natural disasters can even be thrown in from time to time). Drama often crosses over and meshes with other genres.');
INSERT INTO `genres` VALUES (10,'Horror','Horror fiction is fiction in any medium intended to scare, unsettle, or horrify the audience. Historically, the cause of the \"horror\" experience has often been the intrusion of a supernatural element into everyday human experience. Since the 1960s, any work of fiction with a morbid, gruesome, surreal, or exceptionally suspenseful or frightening theme has come to be called \"horror\". Horror fiction often overlaps science fiction or fantasy, all three of which categories are sometimes placed under the umbrella classification speculative fiction.');
INSERT INTO `genres` VALUES (11,'Fiction','Fiction is the telling of stories which are not real. More specifically, fiction is an imaginative form of narrative, one of the four basic rhetorical modes. Although the word fiction is derived from the Latin fingo, fingere, finxi, fictum, \"to form, create\", works of fiction need not be entirely imaginary and may include real people, places, and events. Fiction may be either written or oral. Although not all fiction is necessarily artistic, fiction is largely perceived as a form of art or entertainment. The ability to create fiction and other artistic works is considered to be a fundamental aspect of human culture, one of the defining characteristics of humanity.');
INSERT INTO `genres` VALUES (12,'Fantasy','Fantasy is a genre that uses magic and other supernatural forms as a primary element of plot, theme, and/or setting. Fantasy is generally distinguished from science fiction and horror by the expectation that it steers clear of technological and macabre themes, respectively, though there is a great deal of overlap between the three (collectively known as speculative fiction or science fiction/fantasy).In its broadest sense, fantasy comprises works by many writers, artists, filmmakers, and musicians, from ancient myths and legends to many recent works embraced by a wide audience today, including young adults, most of whom are represented by the works below. ');
INSERT INTO `genres` VALUES (13,'Autobiography','Autobiography is a style of writing that has been around nearly as long as history has been recorded. Yet autobiography was not classified as a genre within itself until the late eighteenth century. Most autobiographies are written from the first person singular perspective. This is fitting because autobiography is usually a story one tells about oneself. It would not naturally follow then that the writer would recount his or her past from a second or third person perspective. The author, the narrator, and the protagonist must share a common identity for the work to be considered an autobiography.');
INSERT INTO `genres` VALUES (14,'Detective',' Books in the detective genre are about a detective, or detectives – either a professional or amateur – who is involved in solving a crime. The detective sometimes has to figure out how the crime was actually pulled off/committed in order to solve the case. The plot follows the detective as they discover clues that lead to the apprehension of the criminal. The detective genre is closely linked and similar to the crime and mystery genres.');
INSERT INTO `genres` VALUES (15,'Crime','The crime genre includes the broad selection of books on criminals and the court system, but the most common focus is investigations and sleuthing. Mystery novels are usually placed into this category, although there is a separate division for \"crime\". It  involves a crime in some way: a crime being committed, or having been committed. A crime story can also be about a criminal’s life. Often crime fiction crosses over or meshes with the suspense, thriller, detective, mystery, action, and/or adventure genres. ');
/*!40000 ALTER TABLE `genres` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `book`
--

LOCK TABLES `book` WRITE;
/*!40000 ALTER TABLE `book` DISABLE KEYS */;
INSERT INTO `book` VALUES (1,'Origin','<p>Robert Langdon, Harvard professor of symbology, arrives at the Guggenheim Museum in Bilbao to attend the unveiling of a discovery that promises to change the face of science forever. The host of the evening is Edmond Kirsch, a billionaire inventor and futurist who was once one of Langdon\'s first students, and who claims to have answered two of the oldest questions of human existence: where do we come from, and where are we going?</p>\n<p>Before the revelation can be made, the carefully staged event collapses into chaos and the discovery is on the verge of being lost for good. Langdon is forced to flee Bilbao with Ambra Vidal, the museum\'s director, guided by a remarkably resourceful artificial intelligence. Their only hope is to reach Barcelona and find the cryptic password that will release Kirsch\'s secret to the world.</p>\n<p>Pursued by an enemy who seems to know their every move, they follow a trail of modern art, hidden history and enigmatic symbols through the city of Gaudí. Origin sets faith against science in a fast-moving thriller that leads to a truth few are prepared to hear.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908609/91ZeWa2jVaL._SL1500_.jpg',480,2017,'English');
INSERT INTO `book` VALUES (2,'Divergent (Divergent #1)','<p>In Beatrice Prior\'s dystopian Chicago world, society is divided into five factions, each dedicated to the cultivation of a particular virtue—Candor (the honest), Abnegation (the selfless), Dauntless (the brave), Amity (the peaceful), and Erudite (the intelligent). On an appointed day of every year, all sixteen-year-olds must select the faction to which they will devote the rest of their lives.</p>\n<p>For Beatrice, the decision is between staying with her family and being who she really is—she can\'t have both. So she makes a choice that surprises everyone, including herself.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908748/81INo4O0ZRL._SL1500_.jpg',487,2012,'English');
INSERT INTO `book` VALUES (3,'Four Blind Mice','<p>Detective Alex Cross is on his way to resign from the Washington, D.C., Police Force when his partner shows up at his door with a case he can\'t refuse. One of John Sampson\'s oldest friends, from their days in Vietnam, has been arrested for murder. Worse yet, he is subject to the iron hand of the United States Army. The evidence against him is strong enough to send him to the gas chamber but Sampson is certain his friend has been framed.</p>\n<p>Drawing on their years of street training and an almost telepathic mutual trust, Cross and Sampson go deep behind military lines to confront the most terrifying-and deadly-killers they have ever encountered.</p>\n<p>On his visits home, Alex must confront another, more harrowing mystery: what\'s the matter with Nana Mama?</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908795/71uqsAEck1L._SL1500_.jpg',416,2003,'English');
INSERT INTO `book` VALUES (4,'101 Essays That Will Change The Way You Think','<p>Over the past few years, Brianna Wiest has gained renown for her deeply moving, philosophical writing. This new compilation of her published work features pieces on why you should pursue purpose over passion, embrace negative thinking, see the wisdom in daily routine, and become aware of the cognitive biases that are creating the way you see your life.</p>\n<p>Some of these pieces have never been seen; others have been read by millions of people around the world. Regardless, each will leave you thinking: this idea changed my life.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908842/71iZi2LqK8L._SL1500_.jpg',334,2016,'English');
INSERT INTO `book` VALUES (5,'Insurgent (Divergent #2)','<p>One choice can transform you—or it can destroy you. But every choice has consequences, and as unrest surges in the factions all around her, Tris Prior must continue trying to save those she loves—and herself—while grappling with haunting questions of grief and forgiveness, identity and loyalty, politics and love.</p>\n<p>Tris\'s initiation day should have been marked by celebration and victory with her chosen faction; instead, the day ended with unspeakable horrors. War now looms as conflict between the factions and their ideologies grows. And in times of war, sides must be chosen, secrets will emerge, and choices will become even more irrevocable—and even more powerful.</p>\n<p>Transformed by her own decisions but also by haunting grief and guilt, radical new discoveries, and shifting relationships, Tris must fully embrace her Divergence, even if she does not know what she may lose by doing so.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908867/81hVQlWoiAL._SL1500_.jpg',525,2012,'English');
INSERT INTO `book` VALUES (6,'Allegiant (Divergent #3)','<p>The faction-based society that Tris Prior once believed in is shattered - fractured by violence and power struggles and scarred by loss and betrayal. So when offered a chance to explore the world past the limits she\'s known, Tris is ready. Perhaps beyond the fence, she and Tobias will find a simple new life together, free from complicated lies, tangled loyalties, and painful memories.</p>\n<p>But Tris\'s new reality is even more alarming than the one she left behind. Old discoveries are quickly rendered meaningless. Explosive new truths change the hearts of those she loves. And once again, Tris must battle to comprehend to complexities of human nature - and of herself - while facing impossible choices about courage, allegiance, sacrifice, and love.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908917/81DPjDhnE-L._SL1500_.jpg',526,2013,'English');
INSERT INTO `book` VALUES (7,'A Game of Thrones (A Song of Ice and Fire #1)','<p>Long ago, in a time forgotten, a preternatural event threw the seasons out of balance. In a land where summers can last decades and winters a lifetime, trouble is brewing. The cold is returning, and in the frozen wastes to the north of Winterfell, sinister and supernatural forces are massing beyond the kingdom’s protective Wall. At the center of the conflict lie the Starks of Winterfell, a family as harsh and unyielding as the land they were born to.</p>\n<p>Sweeping from a land of brutal cold to a distant summertime kingdom of epicurean plenty, here is a tale of lords and ladies, soldiers and sorcerers, assassins and bastards, who come together in a time of grim omens. Here an enigmatic band of warriors bear swords of no human metal; a tribe of fierce wildlings carry men off into madness; a cruel young dragon prince barters his sister to win back his throne; and a determined woman undertakes the most treacherous of journeys.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908946/816fHlL9LjL._SL1500_.jpg',835,1996,'English');
INSERT INTO `book` VALUES (8,'A Clash of Kings (A Song of Ice and Fire #2)','<p>A comet the color of blood and flame cuts across the sky. Two great leaders—Lord Eddard Stark and Robert Baratheon—who hold sway over an age of enforced peace are dead, victims of royal treachery. Now, from the ancient citadel of Dragonstone to the forbidding shores of Winterfell, chaos reigns. Six factions struggle for control of a divided land and the Iron Throne of the Seven Kingdoms, preparing to stake their claims through tempest, turmoil, and war.</p>\n<p>It is a tale in which brother plots against brother and the dead rise to walk in the night. Here a princess masquerades as an orphan boy; a knight of the mind prepares a poison for a treacherous sorceress; and wild men descend from the Mountains of the Moon to ravage the countryside. Against a backdrop of incest and fratricide, alchemy and murder, victory may go to the men and women possessed of the coldest steel...and the coldest hearts. For when kings clash, the whole land trembles.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908974/91sfv7G66NL._SL1500_.jpg',969,2002,'English');
INSERT INTO `book` VALUES (9,'A Storm of Swords (A Song of Ice and Fire #3)','<p>Of the five contenders for power, one is dead, another in disfavor, and still the wars rage as alliances are made and broken. Joffrey sits on the Iron Throne, the uneasy ruler of the Seven Kingdoms. His most bitter rival, Lord Stannis, stands defeated and disgraced, victim of the sorceress who holds him in her thrall. Young Robb still rules the North from the fortress of Riverrun.</p>\n<p>Meanwhile, making her way across a blood-drenched continent is the exiled queen, Daenerys, mistress of the only three dragons still left in the world. And as opposing forces manoeuver for the final showdown, an army of barbaric wildlings arrives from the outermost limits of civilization, accompanied by a horde of mythical Others—a supernatural army of the living dead whose animated corpses are unstoppable.</p>\n<p>As the future of the land hangs in the balance, no one will rest until the Seven Kingdoms have exploded in a veritable storm of swords.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788908997/81qRBhgYPJL._SL1500_.jpg',1177,2003,'English');
INSERT INTO `book` VALUES (10,'A Feast for Crows (A Song of Ice and Fire #4)','<p>Bloodthirsty, treacherous and cunning, the Lannisters are in power on the Iron Throne in the name of the boy-king Tommen. The war in the Seven Kingdoms has burned itself out, but in its bitter aftermath new conflicts spark to life.</p>\n<p>The Martells of Dorne and the Starks of Winterfell seek vengeance for their dead. Euron Crow\'s Eye, as black a pirate as ever raised a sail, returns from the smoking ruins of Valyria to claim the Iron Isles. From the icy north, where Others threaten the Wall, apprentice Maester Samwell Tarly brings a mysterious babe in arms to the Citadel.</p>\n<p>Against a backdrop of incest and fratricide, alchemy and murder, victory will go to the men and women possessed of the coldest steel and the coldest hearts.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909022/81dMAyw4kjL._SL1500_.jpg',1061,2011,'English');
INSERT INTO `book` VALUES (11,'Queen of Air and Darkness (The Dark Artifices #3)','<p>Innocent blood has been spilled on the steps of the Council Hall, the sacred stronghold of the Shadowhunters. In the wake of the tragic death of Livia Blackthorn, the Clave teeters on the brink of civil war.</p>\n<p>One fragment of the Blackthorn family flees to Los Angeles, seeking to discover the source of the disease that is destroying the race of warlocks. Meanwhile, Julian and Emma take desperate measures to put their forbidden love aside and undertake a perilous mission to Faerie to retrieve the Black Volume of the Dead.</p>\n<p>What they find in the Courts is a secret that may tear the Shadow World asunder and open a dark path into a future they could never have imagined. Caught in a race against time, Emma and Julian must save the world of Shadowhunters before the deadly power of the parabatai curse destroys them and everyone they love.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909062/81pkTZ3ovtL._SL1500_.jpg',912,2018,'English');
INSERT INTO `book` VALUES (16,'The Mountain Is You: Transforming Self-Sabotage Into Self-Mastery','<p>This is a book about self-sabotage. Why we do it, when we do it, and how to stop doing it—for good.</p>\n<p>Coexisting but conflicting needs create self-sabotaging behaviors. This is why we resist efforts to change, often until they feel completely futile. But by extracting crucial insight from our most damaging habits, building emotional intelligence by better understanding our brains and bodies, releasing past experiences at a cellular level, and learning to act as our highest potential future selves, we can step out of our own way and into our potential.</p>\n<p>For centuries, the mountain has been used as a metaphor for the big challenges we face, especially ones that seem impossible to overcome.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909083/71AHFDEpkdL._SL1500_.jpg',420,2020,'English');
INSERT INTO `book` VALUES (17,'The Power of Now: A Guide to Spiritual Enlightenment','<p>Eckhart Tolle\'s message is simple: living in the now is the truest path to happiness and enlightenment. And while this message may not seem stunningly original or fresh, Tolle\'s clear writing, supportive voice and enthusiasm make this an excellent manual for anyone who\'s ever wondered what exactly \"living in the now\" means.</p>\n<p>Foremost, Tolle is a world-class teacher, able to explain complicated concepts in concrete language. More importantly, within a chapter of reading this book, readers are already holding the world in a different container--more conscious of how thoughts and emotions get in the way of their ability to live in genuine peace and happiness.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909114/719Cli7_L8L._SL1500_.jpg',229,2004,'English');
INSERT INTO `book` VALUES (18,'The Alchemist','<p>Paulo Coelho\'s enchanting novel has inspired a devoted following around the world.</p>\n<p>This story, dazzling in its powerful simplicity and soul-stirring wisdom, is about an Andalusian shepherd boy named Santiago, who travels from his homeland in Spain to the Egyptian desert in search of a treasure buried near the Pyramids. Along the way he meets a Romany woman, a man who calls himself a king, and an alchemist, all of whom point Santiago in the right direction for his quest.</p>\n<p>No one knows what the treasure is, or whether Santiago will be able to surmount the obstacles in his path; but what starts out as a journey to find worldly goods turns into a discovery of treasure within.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909143/71_2-t7M35L._SL1500_.jpg',182,2014,'English');
INSERT INTO `book` VALUES (19,'Marley and Me: Life and Love With the World\'s Worst Dog','<p>John and Jenny were just beginning their life together. They were young and in love, with a perfect little house and not a care in the world. Then they brought home Marley, a wiggly yellow furball of a puppy. Life would never be the same.</p>\n<p>Marley quickly grew into a barreling, ninety-seven-pound streamroller of a Labrador retriever, a dog like no other. He crashed through screen doors, gouged through drywall, flung drool on guests, stole women\'s undergarments, and ate nearly everything he could get his mouth around, including couches and fine jewelry. Obedience school did no good—Marley was expelled. Neither did the tranquilizers the veterinarian prescribed for him with the admonishment, \"Don\'t hesitate to use these.\"</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909165/81BhE75ojmL._SL1500_.jpg',291,2005,'English');
INSERT INTO `book` VALUES (20,'Ugly Love','<p>When Tate Collins meets airline pilot Miles Archer, she knows it isn’t love at first sight. They wouldn’t even go so far as to consider themselves friends. The only thing Tate and Miles have in common is an undeniable mutual attraction.</p>\n<p>Once their desires are out in the open, they realize they have the perfect set-up. He doesn’t want love, she doesn’t have time for love, so that just leaves the sex. Their arrangement could be surprisingly seamless, as long as Tate can stick to the only two rules Miles has for her. Never ask about the past.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909186/71E8VNPC1dL._SL1500_.jpg',337,2014,'English');
INSERT INTO `book` VALUES (21,'Inferno','<p>Harvard professor of symbology Robert Langdon awakens in an Italian hospital, disoriented and with no recollection of the past thirty-six hours, including the origin of the macabre object hidden in his belongings.</p>\n<p>With a relentless female assassin trailing them through Florence, he and his resourceful doctor, Sienna Brooks, are forced to flee. Embarking on a harrowing journey, they must unravel a series of codes, which are the work of a brilliant scientist whose obsession with the end of the world is matched only by his passion for one of the most influential masterpieces ever written, Dante Alighieri\'s The Inferno.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909207/915Qc30l2aL._SL1500_.jpg',463,2013,'English');
INSERT INTO `book` VALUES (22,'Digital Fortress','<p>When the National Security Agency\'s invincible code-breaking machine encounters a mysterious code it cannot break, the agency calls its head cryptographer, Susan Fletcher, a brilliant and beautiful mathematician. What she uncovers sends shock waves through the corridors of power. The NSA is being held hostage... not by guns or bombs, but by a code so ingeniously complex that if released it would cripple U.S. intelligence.</p>\n<p>Caught in an accelerating tempest of secrecy and lies, Susan Fletcher battles to save the agency she believes in. Betrayed on all sides, she finds herself fighting not only for her country but for her life, and in the end, for the life of the man she loves.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909229/81h1neLmjML._SL1500_.jpg',510,2004,'English');
INSERT INTO `book` VALUES (23,'The Sleeping Doll','<p>When Special Agent Kathryn Dance -- a brilliant interrogator and kinesics expert with the California Bureau of Investigation -- is sent to question the convicted killer Daniel \"Son of Manson\" Pell as a suspect in a newly unearthed crime, she feels both trepidation and electrifying intrigue.</p>\n<p>Pell is serving a life sentence for the brutal murders of the wealthy Croyton family in Carmel years earlier -- a crime mirroring those perpetrated by Charles Manson in the 1960s. But Pell and his cult members were sloppy: Not only were they apprehended, they even left behind a survivor -- the youngest of the Croyton daughters, who, because she was in bed hidden by her toys that terrible night, was dubbed the Sleeping Doll.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909262/715xphdzyFL._SL1429_.jpg',448,2007,'English');
INSERT INTO `book` VALUES (24,'The Martian','<p>Six days ago, astronaut Mark Watney became one of the first people to walk on Mars.</p>\n<p>Now, he’s sure he’ll be the first person to die there. After a dust storm nearly kills him and forces his crew to evacuate while thinking him dead, Mark finds himself stranded and completely alone with no way to even signal Earth that he’s alive—and even if he could get word out, his supplies would be gone long before a rescue could arrive.</p>\n<p>Chances are, though, he won’t have time to starve to death. The damaged machinery, unforgiving environment, or plain-old “human error” are much more likely to kill him first.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909290/71Tp86ptAtL._SL1500_.jpg',384,2014,'English');
INSERT INTO `book` VALUES (25,'Clockwork Angel (The Infernal Devices #1)','<p>In a time when Shadowhunters are barely winning the fight against the forces of darkness, one battle will change the course of history forever. Welcome to the Infernal Devices trilogy, a stunning and dangerous prequel to the New York Times bestselling Mortal Instruments series.</p>\n<p>The year is 1878. Tessa Gray descends into London’s dark supernatural underworld in search of her missing brother. She soon discovers that her only allies are the demon-slaying Shadowhunters—including Will and Jem, the mysterious boys she is attracted to.</p>\n<p>Soon they find themselves up against the Pandemonium Club, a secret organization of vampires, demons, warlocks, and humans. Equipped with a magical army of unstoppable clockwork creatures, the Club is out to rule the British Empire, and only Tessa and her allies can stop them.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909333/81PPFzvLJlL._SL1500_.jpg',479,2010,'English');
INSERT INTO `book` VALUES (26,'Clockwork Prince (The Infernal Devices #2)','<p>In the magical underworld of Victorian London, Tessa Gray has at last found safety with the Shadowhunters. But that safety proves fleeting when rogue forces in the Clave plot to see her protector, Charlotte, replaced as head of the Institute. If Charlotte loses her position, Tessa will be out on the street—and easy prey for the mysterious Magister, who wants to use Tessa’s powers for his own dark ends.</p>\n<p>With the help of the handsome, self-destructive Will and the fiercely devoted Jem, Tessa discovers that the Magister’s war on the Shadowhunters is deeply personal. He blames them for a long-ago tragedy that shattered his life. To unravel the secrets of the past, the trio journeys from mist-shrouded Yorkshire to a manor house that holds untold horrors, from the slums of London to an enchanted ballroom where Tessa discovers that the truth of her parentage is more sinister than she had imagined.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909369/812TlnBSdcL._SL1500_.jpg',498,2011,'English');
INSERT INTO `book` VALUES (27,'Clockwork Princess (The Infernal Devices #3)','<p>Danger and betrayal, love and loss, secrets and enchantment are woven together in the breathtaking finale to the #1 New York Times bestselling Infernal Devices Trilogy, prequel to the internationally bestselling Mortal Instruments series.</p>\n<p>A net of shadows begins to tighten around the Shadowhunters of the London Institute. Mortmain plans to use his Infernal Devices, an army of pitiless automatons, to destroy the Shadowhunters. He needs only one last item to complete his plan: he needs Tessa Gray.</p>\n<p>Charlotte Branwell, head of the London Institute, is desperate to find Mortmain before he strikes. But when Mortmain abducts Tessa, the boys who lay equal claim to her heart, Jem and Will, will do anything to save her. For though Tessa and Jem are now engaged, Will is as much in love with her as ever</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909385/81PiVBD7czL._SL1500_.jpg',567,2013,'English');
INSERT INTO `book` VALUES (28,'The Maze Runner (The Maze Runner #1)','<p>When Thomas wakes up in the lift, the only thing he can remember is his name. He’s surrounded by strangers—boys whose memories are also gone. Outside the towering stone walls that surround the Glade is a limitless, ever-changing maze. It’s the only way out—and no one’s ever made it through alive.</p>\n<p>Then a girl arrives. The first girl ever. And the message she delivers is terrifying.</p>\n<p>Remember. Survive. Run.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909476/91Jra1QAMPL._SL1500_.jpg',384,2009,'English');
INSERT INTO `book` VALUES (29,'The Scorch Trials (The Maze Runner #2)','<p>Solving the Maze was supposed to be the end. Thomas was sure that escape from the Maze would mean freedom for him and the Gladers. But WICKED isn’t done yet. Phase Two has just begun. The Scorch.</p>\n<p>There are no rules. There is no help. You either make it or you die.</p>\n<p>The Gladers have two weeks to cross through the Scorch—the most burned-out section of the world. And WICKED has made sure to adjust the variables and stack the odds against them.</p>\n<p>Friendships will be tested. Loyalties will be broken. All bets are off.</p>\n<p>There are others now. Their survival depends on the Gladers’ destruction—and they’re determined to survive.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909440/7192XDAioPL._SL1200_.jpg',362,2010,'English');
INSERT INTO `book` VALUES (30,'The Death Cure (The Maze Runner #3)','<p>It’s the end of the line. WICKED has taken everything from Thomas: his life, his memories, and now his only friends—the Gladers. But it’s finally over. The trials are complete, after one final test. Will anyone survive?</p>\n<p>What WICKED doesn’t know is that Thomas remembers far more than they think. And it’s enough to prove that he can’t believe a word of what they say. The truth will be terrifying.</p>\n<p>Thomas beat the Maze. He survived the Scorch. He’ll risk anything to save his friends. But the truth might be what ends it all.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909491/91vaqmbaF4L._SL1500_.jpg',325,2011,'English');
INSERT INTO `book` VALUES (31,'The Hunger Games (The Hunger Games #1)','<p>Could you survive on your own in the wild, with every one out to make sure you don\'t live to see the morning?</p>\n<p>In the ruins of a place once known as North America lies the nation of Panem, a shining Capitol surrounded by twelve outlying districts. The Capitol is harsh and cruel and keeps the districts in line by forcing them all to send one boy and one girl between the ages of twelve and eighteen to participate in the annual Hunger Games, a fight to the death on live TV.</p>\n<p>Sixteen-year-old Katniss Everdeen, who lives alone with her mother and younger sister, regards it as a death sentence when she steps forward to take her sister\'s place in the Games. But Katniss has been close to dead before—and survival, for her, is second nature.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909520/61I24wOsn8L._SL1200_.jpg',374,2008,'English');
INSERT INTO `book` VALUES (32,'Catching Fire (The Hunger Games #2)','<p>Against all odds, Katniss Everdeen has won the Hunger Games. She and fellow District 12 tribute Peeta Mellark are miraculously still alive. Katniss should be relieved, happy even. After all, she has returned to her family and her longtime friend, Gale.</p>\n<p>Yet nothing is the way Katniss wishes it to be. Gale holds her at an icy distance. Peeta has turned his back on her completely. And there are whispers of a rebellion against the Capitol—a rebellion that Katniss and Peeta may have helped create. Much to her shock, Katniss has fueled an unrest that she\'s afraid she cannot stop. And what scares her even more is that she\'s not entirely convinced she should try.</p>\n<p>As time draws near for Katniss and Peeta to visit the districts on the Capitol\'s cruel Victory Tour, the stakes are higher than ever. If they can\'t prove, without a shadow of a doubt, that they are lost in their love for each other, the consequences will be horrifying.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909539/61Gs9LIHu8L._SL1200_.jpg',391,2009,'English');
INSERT INTO `book` VALUES (33,'Mockingjay (The Hunger Games #3)','<p>Katniss Everdeen, girl on fire, has survived, even though her home has been destroyed. Gale has escaped. Katniss\'s family is safe. Peeta has been captured by the Capitol. District 13 really does exist. There are rebels. There are new leaders. A revolution is unfolding.</p>\n<p>It is by design that Katniss was rescued from the arena in the cruel and haunting Quarter Quell, and it is by design that she has long been part of the revolution without knowing it. District 13 has come out of the shadows and is plotting to overthrow the Capitol. Everyone, it seems, has had a hand in the carefully laid plans—except Katniss.</p>\n<p>The success of the rebellion hinges on Katniss\'s willingness to be a pawn, to accept responsibility for countless lives, and to change the course of the future of Panem. To do this, she must put aside her feelings of anger and distrust. She must become the rebels\' Mockingjay—no matter what the personal cost.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909557/61n5pTMvmpL._SL1200_.jpg',398,2010,'English');
INSERT INTO `book` VALUES (34,'The Silent Patient','<p>Alicia Berenson’s life is seemingly perfect. A famous painter married to an in-demand fashion photographer, she lives in a grand house with big windows overlooking a park in one of London’s most desirable areas. One evening her husband Gabriel returns home late from a fashion shoot, and Alicia shoots him five times in the face, and then never speaks another word.</p>\n<p>Alicia’s refusal to talk, or give any kind of explanation, turns a domestic tragedy into something far grander, a mystery that captures the public imagination and casts Alicia into notoriety. The price of her art skyrockets, and she, the silent patient, is hidden away from the tabloids and spotlight at the Grove, a secure forensic unit in North London.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909579/91BbLCJOruL._SL1500_.jpg',325,2019,'English');
INSERT INTO `book` VALUES (35,'Murder on the Orient Express','<p>Just after midnight, a snowdrift stops the Orient Express in its tracks. The luxurious train is surprisingly full for the time of the year, but by the morning it is one passenger fewer. An American tycoon lies dead in his compartment, stabbed a dozen times, his door locked from the inside.</p>\n<p>Isolated and with a killer in their midst, detective Hercule Poirot must identify the murderer—in case he or she decides to strike again.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909599/71ihbKf67RL._SL1500_.jpg',274,2007,'English');
INSERT INTO `book` VALUES (36,'Billy Summers','<p>Billy Summers is a man in a room with a gun. He’s a killer for hire and the best in the business. But he’ll do the job only if the target is a truly bad guy. And now Billy wants out. But first there is one last hit.</p>\n<p>Billy is among the best snipers in the world, a decorated Iraq war vet, a Houdini when it comes to vanishing after the job is done. So what could possibly go wrong?</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909621/814Zh1QQJhL._SL1500_.jpg',515,2021,'English');
INSERT INTO `book` VALUES (37,'The Shining','<p>Jack Torrance\'s new job at the Overlook Hotel is the perfect chance for a fresh start. As the off-season caretaker at the atmospheric old hotel, he\'ll have plenty of time to spend reconnecting with his family and working on his writing.</p>\n<p>But as the harsh winter weather sets in, the idyllic location feels ever more remote...and more sinister. And the only one to notice the strange and terrible forces gathering around the Overlook is Danny Torrance, a uniquely gifted five-year-old.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909647/91U7HNa2NQL._SL1500_.jpg',659,1980,'English');
INSERT INTO `book` VALUES (38,'The Taking of Jake Livingston','<p>Get Out meets Danielle Vega in this YA horror where survival is not a guarantee.</p>\n<p>Jake Livingston is one of the only Black kids at St. Clair Prep, one of the others being his infinitely more popular older brother. It’s hard enough fitting in but to make matters worse and definitely more complicated, Jake can see the dead. In fact he sees the dead around him all the time. Most are harmless. Stuck in their death loops as they relive their deaths over and over again, they don’t interact often with people.</p>\n<p>But then Jake meets Sawyer. A troubled teen who shot and killed six kids at a local high school last year before taking his own life. Now a powerful, vengeful ghost, he has plans for his afterlife–plans that include Jake. Suddenly, everything Jake knows about ghosts and the rules to life itself go out the window as Sawyer begins haunting him and bodies turn up in his neighborhood. High school soon becomes a survival game–one Jake is not sure he’s going to win.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909673/81LRJ93QrbL._SL1500_.jpg',224,2021,'English');
INSERT INTO `book` VALUES (39,'Small Favors','<p>Ellerie Downing lives in the quiet town of Amity Falls in the Blackspire Mountain range--five narrow peaks stretching into the sky like a grasping hand, bordered by a nearly impenetrable forest from which the early townsfolk fought off the devils in the woods. To this day, visitors are few and rare. But when a supply party goes missing, some worry that the monsters that once stalked the region have returned.</p>\n<p>As fall turns to winter, more strange activities plague the town. They point to a tribe of devilish and mystical creatures who promise to fulfill the residents\' deepest desires, however grand and impossible, for just a small favor. But their true intentions are much more sinister, and Ellerie finds herself in a race against time before all of Amity Falls, her family, and the boy she loves go up in flames.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909737/91p7pbKRe4L._SL1500_.jpg',480,2021,'English');
INSERT INTO `book` VALUES (40,'The Hollows','<p>From the bestselling author of The House Guest comes a chilling story set deep in the woods…</p>\n<p>With his marriage over and his career in freefall, journalist Tom decides to reconnect with his fourteen-year-old daughter, Frankie. Desperate to spend precious time together now that they live an ocean apart, he brings her to Hollow Falls, a cabin resort deep in the woods of Maine.</p>\n<p>From the outset there’s something a little eerie about the place—strange whispers in the trees, windchimes echoing through the forest—but when Tom meets true-crime podcasters David and Connie, he receives a chilling warning. Hollow Falls has a gruesome history: twenty years ago this week, a double slaying shut down the resort. The crime was never solved, and now the woods are overrun with murder-obsessed tourists looking to mark the grim anniversary.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909805/81ZzsMVGk0L._SL1500_.jpg',335,2021,'English');
INSERT INTO `book` VALUES (41,'The River Has Teeth','<p>Natasha’s sister is missing. Her car was found abandoned on the edge of a local nature preserve known as the Bend, but as the case goes cold, Natasha’s loss turns to burning anger. She’ll do anything to find answers.</p>\n<p>Della’s family has channeled magic from the Bend for generations, providing spells for the desperate. But when Natasha appears on her doorstep, Della knows it will take more than simple potions to help her. But Della has her own secrets to hide. Because Della thinks she knows the beast who’s responsible for the disappearance — her own mother, who was turned into a terrible monster by magic gone wrong.</p>\n<p>Natasha is angry. Della has little to lose.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909824/81H2fIyQJoL._SL1500_.jpg',400,2021,'English');
INSERT INTO `book` VALUES (42,'Come With Me','<p>A masterful, heart-palpitating novel of small-town horror and psychological dread from a Bram Stoker nominee.</p>\n<p>Aaron Decker\'s life changes one December morning when his wife Allison is killed. Haunted by her absence--and her ghost--Aaron goes through her belongings, where he finds a receipt for a motel room in another part of the country. Piloted by grief and an increasing sense of curiosity, Aaron embarks on a journey to discover what Allison had been doing in the weeks prior to her death.</p>\n<p>Yet Aaron is unprepared to discover the dark secrets Allison kept, the death and horror that make up the tapestry of her hidden life. And with each dark secret revealed, Aaron becomes more and more consumed by his obsession to learn the terrifying truth about the woman who had been his wife, even if it puts his own life at risk.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909844/81kgirT0AyL._SL1500_.jpg',352,2021,'English');
INSERT INTO `book` VALUES (43,'Rebecca','<p>Last night I dreamt I went to Manderley again...</p>\n<p>Working as a lady\'s companion, the heroine of Rebecca learns her place. Her future looks bleak until, on a trip to the South of France, she meets Max de Winter, a handsome widower whose sudden proposal of marriage takes her by surprise. She accepts, but whisked from glamorous Monte Carlo to the ominous and brooding Manderley, the new Mrs de Winter finds Max a changed man. And the memory of his dead wife Rebecca is forever kept alive by the forbidding housekeeper, Mrs Danvers...</p>\n<p>Not since Jane Eyre has a heroine faced such difficulty with the Other Woman. An international bestseller that has never gone out of print, Rebecca is the haunting story of a young girl consumed by love and the struggle to find her identity.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909862/A1eYyR4cQRL._SL1500_.jpg',428,2003,'English');
INSERT INTO `book` VALUES (44,'It','<p>Welcome to Derry, Maine ...</p>\n<p>It’s a small city, a place as hauntingly familiar as your own hometown. Only in Derry the haunting is real ...</p>\n<p>They were seven teenagers when they first stumbled upon the horror. Now they are grown-up men and women who have gone out into the big world to gain success and happiness. But none of them can withstand the force that has drawn them back to Derry to face the nightmare without an end, and the evil without a name.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909880/71I9hVz4IKL._SL1500_.jpg',1116,1987,'English');
INSERT INTO `book` VALUES (45,'The Final Girl Support Group','<p>A fast-paced, thrilling horror novel that follows a group of heroines to die for, from the brilliant New York Times bestselling author of The Southern Book Club\'s Guide to Slaying Vampires.</p>\n<p>In horror movies, the final girl is the one who\'s left standing when the credits roll. The one who fought back, defeated the killer, and avenged her friends. The one who emerges bloodied but victorious. But after the sirens fade and the audience moves on, what happens to her?</p>\n<p>Lynnette Tarkington is a real-life final girl who survived a massacre twenty-two years ago, and it has defined every day of her life since. And she\'s not alone.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909899/71wz8u2Am8L._SL1500_.jpg',352,2021,'English');
INSERT INTO `book` VALUES (46,'Not a Happy Family','<p>In this family, everyone is keeping secrets--especially the dead.</p>\n<p>Brecken Hill in upstate New York is an expensive place to live. You have to be rich to have a house there. And they don\'t come much richer than Fred and Sheila Mercer. But even all their money can\'t protect them when a killer comes to call.</p>\n<p>The Mercers are brutally murdered the night after an Easter Dinner with their three adult kids. Who, of course, are devastated. Or are they? They each stand to inherit millions. They were never a happy family, thanks to their capricious father and neglectful mother, but perhaps one of them is more disturbed than anyone knew.</p>\n<p>Did one of them snap after that dreadful evening? Or was it someone else that night who crept in with the worst of intentions? It must be. After all, if one of your siblings was a psychopath, you\'d know.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909923/81zH5-Q6UAL._SL1500_.jpg',352,2021,'English');
INSERT INTO `book` VALUES (47,'What We Devour','<p>Lorena Adler has a secret—she holds the power of the banished gods, the Noble and the Vile, inside her. She has spent her entire life hiding from the world and her past. She’s content to spend her days as an undertaker in a small town, marry her best friend, Julian, and live an unfulfilling life so long as no one uncovers her true nature.</p>\n<p>But when the notoriously bloodthirsty and equally Vile crown prince comes to arrest Julian’s father, he immediately recognizes Lorena for what she is. So she makes a deal—a fair trial for her betrothed’s father in exchange for her service to the crown.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909952/710pMQx020L._SL1500_.jpg',336,2021,'English');
INSERT INTO `book` VALUES (48,'Eve (#1)','<p>Where do you go when nowhere is safe?</p>\n<p>Sixteen years after a deadly virus wiped out most of Earth\'s population, the world is a perilous place. Eighteen-year-old Eve has never been beyond the heavily guarded perimeter of her school, where she and two hundred other orphaned girls have been promised a future as the teachers and artists of the New America. But the night before graduation, Eve learns the shocking truth about her school\'s real purpose and the horrifying fate that awaits her.</p>\n<p>Fleeing the only home she\'s ever known, Eve sets off on a long, treacherous journey, searching for a place she can survive. Along the way she encounters Arden, her former rival from school, and Caleb, a rough, rebellious boy living in the wild. Separated from men her whole life, Eve has been taught to fear them, but Caleb slowly wins her trust... and her heart. He promises to protect her, but when soldiers begin hunting them, Eve must choose between true love and her life.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910002/41n0mfLtUpL.jpg',336,2011,'English');
INSERT INTO `book` VALUES (49,'Once (Eve #2)','<p>When you\'re being hunted, who can you trust?</p>\n<p>For the first time since she escaped from her school many months ago, Eve can sleep soundly. She\'s living in Califia, a haven for women, protected from the terrifying fate that awaits orphaned girls in The New America. But her safety came at a price: She was forced to abandon Caleb, the boy she loves, wounded and alone at the city gates.</p>\n<p>When Eve gets word that Caleb is in trouble, she sets out into the wild again to rescue him, only to be captured and brought to the City of Sand, the capital of The New America. Trapped inside the City walls, Eve uncovers a shocking secret about her past--and is forced to confront the harsh reality of her future. When she discovers Caleb is alive, Eve attempts to flee her prison so they can be together--but the consequences could be deadly. She must make a desperate choice to save the ones she loves . . . or risk losing Caleb forever</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788909979/5136HGt32OL.jpg',354,2012,'English');
INSERT INTO `book` VALUES (50,'Every Last Secret','<p>Welcome to the neighborhood. Watch your husband, watch your friends, and watch your back.</p>\n<p>Cat Winthorpe has worked hard to get what she has: a gorgeous home; social standing; and William, her successful, handsome husband. Then a friendly new couple moves into the estate next door. While cautious, a good neighbor like Cat greets them with open arms and warm hospitality.</p>\n<p>Neena Ryder isn’t a fellow lady of leisure. A life coach with off-the-rack dresses, personal issues, and a husband who hasn’t delivered, she’s anxious to move up in the world. This beautiful new town is a step in the right direction. It’s also making Neena aware of what she doesn’t have. Namely, William.</p>\n<p>When Neena’s infatuation escalates into obsession, it’s just a matter of eliminating a few obstacles to get the life she wants. The life next door.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910044/81201_KiB7L._SL1500_.jpg',291,2020,'English');
INSERT INTO `book` VALUES (51,'The Cruel Prince (The Folk of the Air #1)','<p>Of course I want to be like them. They’re beautiful as blades forged in some divine fire. They will live forever. And Cardan is even more beautiful than the rest. I hate him more than all the others. I hate him so much that sometimes when I look at him, I can hardly breathe.</p>\n<p>Jude was seven when her parents were murdered and she and her two sisters were stolen away to live in the treacherous High Court of Faerie. Ten years later, Jude wants nothing more than to belong there, despite her mortality. But many of the fey despise humans. Especially Prince Cardan, the youngest and wickedest son of the High King.</p>\n<p>To win a place at the Court, she must defy him–and face the consequences.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910068/91dQRqjWTbL._SL1500_.jpg',370,2018,'English');
INSERT INTO `book` VALUES (52,'The Wicked King (The Folk of the Air #2)','<p>You must be strong enough to strike and strike and strike again without tiring. The first lesson is to make yourself strong.</p>\n<p>After the jaw-dropping revelation that Oak is the heir to Faerie, Jude must keep her brother safe. To do so, she has bound the wicked king, Cardan, to her, and made herself the power behind the throne. Navigating the constantly shifting political alliances of Faerie would be difficult enough if Cardan were easy to control. But he does everything in his power to humiliate and undermine her even as his fascination with her remains undiminished.</p>\n<p>When it becomes all too clear that someone close to Jude means to betray her, threatening her own life and the lives of everyone she loves, Jude must uncover the traitor and fight her own complicated feelings for Cardan to maintain control as a mortal in a Faerie world.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910079/91dGYy9t45L._SL1500_.jpg',336,2019,'English');
INSERT INTO `book` VALUES (53,'The Queen of Nothing (The Folk of the Air #3)','<p>He will be destruction of the crown and the ruination of the throne.</p>\n<p>Power is much easier to acquire than it is to hold onto. Jude learned this lesson when she released her control over the wicked king, Cardan, in exchange for immeasurable power. Now as the exiled mortal Queen of Faerie, Jude is powerless and left reeling from Cardan’s betrayal. She bides her time determined to reclaim everything he took from her.</p>\n<p>Opportunity arrives in the form of her deceptive twin sister, Taryn, whose mortal life is in peril. Jude must risk venturing back into the treacherous Faerie Court, and confront her lingering feelings for Cardan, if she wishes to save her sister.</p>\n<p>But Elfhame is not as she left it. War is brewing. As Jude slips deep within enemy lines she becomes ensnared in the conflict’s bloody politics.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910093/91lnRGu3qrL._SL1500_.jpg',300,2019,'English');
INSERT INTO `book` VALUES (54,'Lady Midnight (The Dark Artifices #1)','<p>The Shadowhunters of Los Angeles star in the first novel in Cassandra Clare’s newest series, The Dark Artifices, a sequel to the internationally bestselling Mortal Instruments series. Lady Midnight is a Shadowhunters novel.</p>\n<p>It’s been five years since the events of City of Heavenly Fire that brought the Shadowhunters to the brink of oblivion. Emma Carstairs is no longer a child in mourning, but a young woman bent on discovering what killed her parents and avenging her losses.</p>\n<p>Together with her parabatai Julian Blackthorn, Emma must learn to trust her head and her heart as she investigates a demonic plot that stretches across Los Angeles, from the Sunset Strip to the enchanted sea that pounds the beaches of Santa Monica. If only her heart didn’t lead her in treacherous directions…</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910117/81hJrB5mOiL._SL1500_.jpg',669,2016,'English');
INSERT INTO `book` VALUES (55,'Lord of Shadows (The Dark Artifices #2)','<p>Would you trade your soul mate for your soul?</p>\n<p>A Shadowhunter’s life is bound by duty. Constrained by honor. The word of a Shadowhunter is a solemn pledge, and no vow is more sacred than the vow that binds parabatai, warrior partners—sworn to fight together, die together, but never to fall in love.</p>\n<p>Emma Carstairs has learned that the love she shares with her parabatai, Julian Blackthorn, isn’t just forbidden—it could destroy them both. She knows she should run from Julian. But how can she when the Blackthorns are threatened by enemies on all sides?</p>\n<p>Their only hope is the Black Volume of the Dead, a spell book of terrible power.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910139/81J6kqIlIhL._SL1500_.jpg',669,2017,'English');
INSERT INTO `book` VALUES (56,'Six of Crows (Six of Crows #1)','<p>Ketterdam: a bustling hub of international trade where anything can be had for the right price—and no one knows that better than criminal prodigy Kaz Brekker. Kaz is offered a chance at a deadly heist that could make him rich beyond his wildest dreams. But he can’t pull it off alone....</p>\n<p>Kaz’s crew is the only thing that might stand between the world and destruction—if they don’t kill each other first.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910167/91oxx24xdXL._SL1500_.jpg',465,2015,'English');
INSERT INTO `book` VALUES (57,'Crooked Kingdom (Six of Crows #2)','<p>Welcome to the world of the Grisha.</p>\n<p>Kaz Brekker and his crew of deadly outcasts have just pulled off a heist so daring even they didn\'t think they\'d survive. But instead of divvying up a fat reward, they\'re right back to fighting for their lives. Double-crossed and badly weakened, the crew is low on resources, allies, and hope.</p>\n<p>As powerful forces from around the world descend on Ketterdam to root out the secrets of the dangerous drug known as jurda parem, old rivals and new enemies emerge to challenge Kaz\'s cunning and test the team\'s fragile loyalties. A war will be waged on the city\'s dark and twisting streets - a battle for revenge and redemption that will decide the fate of the Grisha world.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910181/91-Np9dLWgL._SL1500_.jpg',561,2016,'English');
INSERT INTO `book` VALUES (58,'Capture the Crown','<p>Gemma Ripley has a reputation for being a pampered princess who is more interested in pretty gowns, sparkling jewelry, and other frivolous things than learning how to rule the kingdom of Andvari. But her carefully crafted persona is just an act to hide the fact that Gemma is a powerful mind magier—and a spy.</p>\n<p>Gemma is undercover, trying to figure out who is stealing large amounts of tearstone from one of the Ripley royal mines when she encounters Prince Leonidas Morricone of Morta—her mortal enemy. Gemma tries to steer clear of the handsome prince, but when she finds herself behind enemy lines, she reluctantly joins forces with Leo. Also coming to Gemma’s aid is Grimley, her beloved gargoyle.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910206/81GUwR_gdaS._SL1500_.jpg',464,2021,'English');
INSERT INTO `book` VALUES (59,'When Breath Becomes Air','<p>At the age of thirty-six, on the verge of completing a decade’s worth of training as a neurosurgeon, Paul Kalanithi was diagnosed with stage IV lung cancer. One day he was a doctor treating the dying, and the next he was a patient struggling to live. And just like that, the future he and his wife had imagined evaporated.</p>\n<p>When Breath Becomes Air chronicles Kalanithi’s transformation from a naïve medical student “possessed,” as he wrote, “by the question of what, given that all organisms die, makes a virtuous and meaningful life” into a neurosurgeon at Stanford working in the brain, the most critical place for human identity, and finally into a patient and new father confronting his own mortality.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910229/61gwba1pQnL._SL1500_.jpg',229,2016,'English');
INSERT INTO `book` VALUES (60,'The Choice: Embrace the Possible','<p>It’s 1944 and sixteen-year-old ballerina and gymnast Edith Eger is sent to Auschwitz. Separated from her parents on arrival, she endures unimaginable experiences, including being made to dance for the infamous Josef Mengele. When the camp is finally liberated, she is pulled from a pile of bodies, barely alive.</p>\n<p>The horrors of the Holocaust didn’t break Edith. In fact, they helped her learn to live again with a life-affirming strength and a truly remarkable resilience. The Choice is her unforgettable story.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910252/81ct5C3MN-L._SL1500_.jpg',289,2017,'English');
INSERT INTO `book` VALUES (61,'A Man Called Ove','<p>A grumpy yet loveable man finds his solitary world turned on its head when a boisterous young family moves in next door.</p>\n<p>Meet Ove. He\'s a curmudgeon, the kind of man who points at people he dislikes as if they were burglars caught outside his bedroom window. He has staunch principles, strict routines, and a short fuse. People call him the bitter neighbor from hell, but must Ove be bitter just because he doesn\'t walk around with a smile plastered to his face all the time?</p>\n<p>Behind the cranky exterior there is a story and a sadness. So when one November morning a chatty young couple with two chatty young daughters move in next door and accidentally flatten Ove\'s mailbox, it is the lead-in to a comical and heartwarming tale of unkempt cats, unexpected friendship, and the ancient art of backing up a U-Haul. All of which will change one cranky old man and a local residents\' association to their very foundations.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910272/81g2oEdeGTL._SL1500_.jpg',337,2014,'English');
INSERT INTO `book` VALUES (62,'21 Lessons for the 21st Century','<p>In Sapiens, he explored our past. In Homo Deus, he looked to our future. Now, one of the most innovative thinkers on the planet turns to the present to make sense of today\'s most pressing issues.</p>\n<p>How do computers and robots change the meaning of being human? How do we deal with the epidemic of fake news? Are nations and religions still relevant? What should we teach our children?</p>\n<p>Yuval Noah Harari\'s 21 Lessons for the 21st Century is a probing and visionary investigation into today\'s most urgent issues as we move into the uncharted territory of the future. As technology advances faster than our understanding of it, hacking becomes a tactic of war, and the world feels more polarized than ever, Harari addresses the challenge of navigating life in the face of constant and disorienting change and raises the important questions we need to ask ourselves in order to survive.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910296/71hX-r-gl_L._SL1500_.jpg',327,2018,'English');
INSERT INTO `book` VALUES (63,'Homo Deus: A History of Tomorrow','<p>Yuval Noah Harari, author of the critically-acclaimed New York Times bestseller and international phenomenon Sapiens, returns with an equally original, compelling, and provocative book, turning his focus toward humanity’s future, and our quest to upgrade humans into gods.</p>\n<p>Over the past century humankind has managed to do the impossible and rein in famine, plague, and war. This may seem hard to accept, but, as Harari explains in his trademark style—thorough, yet riveting—famine, plague and war have been transformed from incomprehensible and uncontrollable forces of nature into manageable challenges.</p>\n<p>For the first time ever, more people die from eating too much than from eating too little; more people die from old age than from infectious diseases; and more people commit suicide than are killed by soldiers, terrorists and criminals put together. The average American is a thousand times more likely to die from binging at McDonalds than from being blown up by Al Qaeda.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910321/71NwNj_vUcL._SL1500_.jpg',450,2017,'English');
INSERT INTO `book` VALUES (64,'A Brief History of Time','<p>In the ten years since its publication in 1988, Stephen Hawking\'s classic work has become a landmark volume in scientific writing, with more than nine million copies in forty languages sold worldwide. That edition was on the cutting edge of what was then known about the origins and nature of the universe.</p>\n<p>But the intervening years have seen extraordinary advances in the technology of observing both the micro- and the macrocosmic worlds. These observations have confirmed many of Professor Hawking\'s theoretical predictions in the first edition of his book, including the recent discoveries of the Cosmic Background Explorer satellite (COBE), which probed back in time to within 300,000 years of the universe\'s beginning and revealed wrinkles in the fabric of space-time that he had projected.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910352/91ebghaV-eL._SL1500_.jpg',212,1998,'English');
INSERT INTO `book` VALUES (65,'A Short History of Nearly Everything','<p>In Bryson\'s biggest book, he confronts his greatest challenge: to understand—and, if possible, answer—the oldest, biggest questions we have posed about the universe and ourselves. Taking as territory everything from the Big Bang to the rise of civilization, Bryson seeks to understand how we got from there being nothing at all to there being us.</p>\n<p>To that end, he has attached himself to a host of the world’s most advanced (and often obsessed) archaeologists, anthropologists, and mathematicians, travelling to their offices, laboratories, and field camps. He has read (or tried to read) their books, pestered them with questions, apprenticed himself to their powerful minds.</p>\n<p>A Short History of Nearly Everything is the record of this quest, and it is a sometimes profound, sometimes funny, and always supremely clear and entertaining adventure in the realms of human knowledge, as only Bill Bryson can render it.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910373/71sY8PAovwL._SL1500_.jpg',544,2004,'English');
INSERT INTO `book` VALUES (66,'Ghost: Confessions of a Counterterrorism Agent','<p>In this hard-hitting memoir, Fred Burton, a key figure in international counterterrorism and domestic spycraft, emerges from the shadows to reveal who he is, what he has accomplished, and the threats that lurk unseen except by an experienced, worldly-wise few.</p>\n<p>Plunging readers into the murky world of violent religious extremism that spans the streets of Middle Eastern cities and the informant-filled alleys of American slums, Burton takes us behind the scenes to reveal how the United States tracked Libya-linked master terrorist Abu Nidal; captured Ramzi Yusef, architect of the 1993 World Trade Center bombing; and pursued the assassins of major figures including Yitzhak Rabin, Meir Kahane, and General Muhammad Zia-ul-Haq, the president of Pakistan–classic cases that have sobering new meaning in the treacherous years since 9/11.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910405/71MUt5oftVL._SL1500_.jpg',288,2008,'English');
INSERT INTO `book` VALUES (67,'The Da Vinci Code','<p>While in Paris, Harvard symbologist Robert Langdon is awakened by a phone call in the dead of the night. The elderly curator of the Louvre has been murdered inside the museum, his body covered in baffling symbols.</p>\n<p>As Langdon and gifted French cryptologist Sophie Neveu sort through the bizarre riddles, they are stunned to discover a trail of clues hidden in the works of Leonardo da Vinci—clues visible for all to see and yet ingeniously disguised by the painter.</p>\n<p>Even more startling, the late curator was involved in the Priory of Sion—a secret society whose members included Sir Isaac Newton, Victor Hugo, and Da Vinci—and he guarded a breathtaking historical secret.</p>\n<p>Unless Langdon and Neveu can decipher the labyrinthine puzzle—while avoiding the faceless adversary who shadows their every move—the explosive, ancient truth will be lost forever.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910424/815WORuYMML._SL1500_.jpg',489,2006,'English');
INSERT INTO `book` VALUES (68,'Deception Point','<p>A shocking scientific discovery. A conspiracy of staggering brilliance. A thriller unlike any you\'ve ever read....</p>\n<p>When a NASA satellite discovers an astonishingly rare object buried deep in the Arctic ice, the floundering space agency proclaims a much-needed victory—a victory with profound implications for NASA policy and the impending presidential election.</p>\n<p>To verify the authenticity of the find, the White House calls upon the skills of intelligence analyst Rachel Sexton. Accompanied by a team of experts, including the charismatic scholar Michael Tolland, Rachel travels to the Arctic and uncovers the unthinkable: evidence of scientific trickery—a bold deception that threatens to plunge the world into controversy.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910445/710XdfRWRuL._SL1500_.jpg',556,2002,'English');
INSERT INTO `book` VALUES (69,'It Ends with Us','<p>Sometimes it is the one who loves you who hurts you the most.</p>\n<p>Lily hasn’t always had it easy, but that’s never stopped her from working hard for the life she wants. She’s come a long way from the small town in Maine where she grew up — she graduated from college, moved to Boston, and started her own business. So when she feels a spark with a gorgeous neurosurgeon named Ryle Kincaid, everything in Lily’s life suddenly seems almost too good to be true.</p>\n<p>Ryle is assertive, stubborn, maybe even a little arrogant. He’s also sensitive, brilliant, and has a total soft spot for Lily. And the way he looks in scrubs certainly doesn’t hurt. Lily can’t get him out of her head.</p>\n<p>But Ryle’s complete aversion to relationships is disturbing. Even as Lily finds herself becoming the exception to his “no dating” rule, she can’t help but wonder what made him that way in the first place.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910518/81s0B6NYXML._SL1500_.jpg',385,2016,'English');
INSERT INTO `book` VALUES (70,'Verity','<p>Lowen Ashleigh is a struggling writer on the brink of financial ruin when she accepts the job offer of a lifetime. Jeremy Crawford, husband of bestselling author Verity Crawford, has hired Lowen to complete the remaining books in a successful series his injured wife is unable to finish.</p>\n<p>Lowen arrives at the Crawford home, ready to sort through years of Verity\'s notes and outlines, hoping to find enough material to get her started. What Lowen doesn\'t expect to uncover in the chaotic office is an unfinished autobiography Verity never intended for anyone to read. Page after page of bone-chilling admissions, including Verity\'s recollection of what really happened the day her daughter died.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1788910541/91SzIoUOaJL._SL1500_.jpg',324,2018,'English');
INSERT INTO `book` VALUES (88,'The Calamity Club','<p>Oxford, Mississippi, 1933.</p>\n<p>Abandoned by her mother one Christmas Eve, eleven-year-old Meg Lefleur has learned the hard way to rely on no one. Now one of the unadoptable “big girls” at the Lafayette County Orphan Asylum, she fights each day to keep her spirit unbowed.</p>\n<p>Birdie Calhoun, unmarried and outspoken, has come to Oxford to ask her socialite sister to help the struggling family she’s left behind. But as the Depression tightens its grip, Birdie discovers her sister’s seemingly charmed life is a tapestry of lies.</p>\n<p>Then, Birdie encounters Charlie, a woman running low on luck with little left to lose. When their fates—and Meg’s—converge, Charlie comes up with an audacious plan to claim what’s right­fully theirs. But in a place and time where hypoc­risy is rife and women’s freedom is fragile, even the smallest act of defiance can have dangerous consequences.</p>\n<p>The Calamity Club will make you laugh, cry, and cheer—an epic testament to underestimated women who know that calamity can be the spark of new beginnings. This is Kathryn Stockett at her most confident, heartfelt, and hilarious—the trium­phant return of one of the most beloved storytellers of our time.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1790099106/book_covers/uc83yksbn3kao0spikdb.jpg',656,2026,'English');
INSERT INTO `book` VALUES (90,'The Iron Flame','<p>Everyone expected <b>Violet Sorrengail</b> to die during her first year at Basgiath War College—Violet included. But Threshing was only the first impossible test meant to weed out the weak-willed, the unworthy, and the unlucky. Now the real training begins, and Violet’s wondering how she’ll get through it. It’s not just that it’s grueling and maliciously brutal, or even that it’s designed to stretch the riders’ capacity for pain beyond endurance. It’s the new vice commandant, who’s made it his personal mission to teach Violet exactly how powerless she is—unless she betrays the man she loves.</p>\n<p>Although Violet’s body is weaker and frailer than everyone else’s, she has her wits—and a will of iron. Leadership forgets the most important lesson Basgiath taught her: Dragon riders make their own rules. But determination to survive won’t be enough this year, because Violet knows the secret hidden for centuries at Basgiath War College—and nothing, not even dragon fire, may be enough to save them in the end.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1790285699/book_covers/ajpopcogx7uxjwvr6uqf.jpg',623,2023,'English');
INSERT INTO `book` VALUES (92,'Crime and Punishment','<p>Raskolnikov, a destitute and desperate former student, wanders through the slums of St Petersburg and commits a random murder without remorse or regret. He imagines himself to be a great man, a Napoleon: acting for a higher purpose beyond conventional moral law. But as he embarks on a dangerous game of cat and mouse with a suspicious police investigator, Raskolnikov is pursued by the growing voice of his conscience and finds the noose of his own guilt tightening around his neck. Only Sonya, a downtrodden prostitute, can offer the chance of redemption.</p>\n<p>This vivid translation by David McDuff has been acclaimed as the most accessible version of Dostoyevsky’s great novel, rendering its dialogue with a unique force and naturalism. This edition also includes a chronology of Dostoyevsky’s life and work.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1796418880/book_covers/nnxblkeztljss3um2p1u.avif',671,1866,'English');
INSERT INTO `book` VALUES (93,'Good Omens: The Nice and Accurate Prophecies of Agnes Nutter, Witch','<p>The world will end on Saturday. Next Saturday. Just before dinner, according to The Nice and Accurate Prophecies of Agnes Nutter, Witch, the world\'s only completely accurate book of prophecies written in 1655.</p>\n<p>The armies of Good and Evil are amassing and everything appears to be going according to Divine Plan. Except that a somewhat fussy angel and a fast-living demon are not actually looking forward to the coming Rapture. And someone seems to have misplaced the Antichrist.</p>',NULL,NULL,'https://res.cloudinary.com/c2zyj8h3/image/upload/v1796760401/book_covers/gmrrjkdaxhdm2svqdldr.avif',384,2007,'English');
/*!40000 ALTER TABLE `book` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `books_author`
--

LOCK TABLES `books_author` WRITE;
/*!40000 ALTER TABLE `books_author` DISABLE KEYS */;
INSERT INTO `books_author` VALUES (1,1);
INSERT INTO `books_author` VALUES (2,2);
INSERT INTO `books_author` VALUES (3,3);
INSERT INTO `books_author` VALUES (4,4);
INSERT INTO `books_author` VALUES (2,5);
INSERT INTO `books_author` VALUES (2,6);
INSERT INTO `books_author` VALUES (5,7);
INSERT INTO `books_author` VALUES (5,8);
INSERT INTO `books_author` VALUES (5,9);
INSERT INTO `books_author` VALUES (5,10);
INSERT INTO `books_author` VALUES (6,11);
INSERT INTO `books_author` VALUES (4,16);
INSERT INTO `books_author` VALUES (7,17);
INSERT INTO `books_author` VALUES (8,18);
INSERT INTO `books_author` VALUES (9,19);
INSERT INTO `books_author` VALUES (10,20);
INSERT INTO `books_author` VALUES (1,21);
INSERT INTO `books_author` VALUES (1,22);
INSERT INTO `books_author` VALUES (11,23);
INSERT INTO `books_author` VALUES (12,24);
INSERT INTO `books_author` VALUES (6,25);
INSERT INTO `books_author` VALUES (6,26);
INSERT INTO `books_author` VALUES (6,27);
INSERT INTO `books_author` VALUES (13,28);
INSERT INTO `books_author` VALUES (13,29);
INSERT INTO `books_author` VALUES (13,30);
INSERT INTO `books_author` VALUES (14,31);
INSERT INTO `books_author` VALUES (14,32);
INSERT INTO `books_author` VALUES (14,33);
INSERT INTO `books_author` VALUES (15,34);
INSERT INTO `books_author` VALUES (16,35);
INSERT INTO `books_author` VALUES (17,36);
INSERT INTO `books_author` VALUES (17,37);
INSERT INTO `books_author` VALUES (18,38);
INSERT INTO `books_author` VALUES (19,39);
INSERT INTO `books_author` VALUES (20,40);
INSERT INTO `books_author` VALUES (21,41);
INSERT INTO `books_author` VALUES (22,42);
INSERT INTO `books_author` VALUES (23,43);
INSERT INTO `books_author` VALUES (17,44);
INSERT INTO `books_author` VALUES (24,45);
INSERT INTO `books_author` VALUES (25,46);
INSERT INTO `books_author` VALUES (26,47);
INSERT INTO `books_author` VALUES (27,48);
INSERT INTO `books_author` VALUES (27,49);
INSERT INTO `books_author` VALUES (28,50);
INSERT INTO `books_author` VALUES (29,51);
INSERT INTO `books_author` VALUES (29,52);
INSERT INTO `books_author` VALUES (29,53);
INSERT INTO `books_author` VALUES (7,54);
INSERT INTO `books_author` VALUES (7,55);
INSERT INTO `books_author` VALUES (30,56);
INSERT INTO `books_author` VALUES (30,57);
INSERT INTO `books_author` VALUES (31,58);
INSERT INTO `books_author` VALUES (32,59);
INSERT INTO `books_author` VALUES (33,60);
INSERT INTO `books_author` VALUES (34,61);
INSERT INTO `books_author` VALUES (35,62);
INSERT INTO `books_author` VALUES (35,63);
INSERT INTO `books_author` VALUES (36,64);
INSERT INTO `books_author` VALUES (37,65);
INSERT INTO `books_author` VALUES (38,66);
INSERT INTO `books_author` VALUES (1,67);
INSERT INTO `books_author` VALUES (1,68);
INSERT INTO `books_author` VALUES (10,69);
INSERT INTO `books_author` VALUES (10,70);
INSERT INTO `books_author` VALUES (40,88);
INSERT INTO `books_author` VALUES (41,90);
INSERT INTO `books_author` VALUES (44,92);
INSERT INTO `books_author` VALUES (45,93);
INSERT INTO `books_author` VALUES (46,93);
/*!40000 ALTER TABLE `books_author` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping data for table `genres_in_books`
--

LOCK TABLES `genres_in_books` WRITE;
/*!40000 ALTER TABLE `genres_in_books` DISABLE KEYS */;
INSERT INTO `genres_in_books` VALUES (7,1);
INSERT INTO `genres_in_books` VALUES (8,2);
INSERT INTO `genres_in_books` VALUES (11,2);
INSERT INTO `genres_in_books` VALUES (14,3);
INSERT INTO `genres_in_books` VALUES (15,3);
INSERT INTO `genres_in_books` VALUES (5,4);
INSERT INTO `genres_in_books` VALUES (8,5);
INSERT INTO `genres_in_books` VALUES (11,5);
INSERT INTO `genres_in_books` VALUES (8,6);
INSERT INTO `genres_in_books` VALUES (11,6);
INSERT INTO `genres_in_books` VALUES (2,7);
INSERT INTO `genres_in_books` VALUES (9,7);
INSERT INTO `genres_in_books` VALUES (11,7);
INSERT INTO `genres_in_books` VALUES (2,8);
INSERT INTO `genres_in_books` VALUES (9,8);
INSERT INTO `genres_in_books` VALUES (11,8);
INSERT INTO `genres_in_books` VALUES (2,9);
INSERT INTO `genres_in_books` VALUES (9,9);
INSERT INTO `genres_in_books` VALUES (11,9);
INSERT INTO `genres_in_books` VALUES (2,10);
INSERT INTO `genres_in_books` VALUES (9,10);
INSERT INTO `genres_in_books` VALUES (11,10);
INSERT INTO `genres_in_books` VALUES (4,11);
INSERT INTO `genres_in_books` VALUES (8,11);
INSERT INTO `genres_in_books` VALUES (12,11);
INSERT INTO `genres_in_books` VALUES (5,16);
INSERT INTO `genres_in_books` VALUES (5,17);
INSERT INTO `genres_in_books` VALUES (6,17);
INSERT INTO `genres_in_books` VALUES (5,18);
INSERT INTO `genres_in_books` VALUES (6,18);
INSERT INTO `genres_in_books` VALUES (13,19);
INSERT INTO `genres_in_books` VALUES (4,20);
INSERT INTO `genres_in_books` VALUES (9,20);
INSERT INTO `genres_in_books` VALUES (7,21);
INSERT INTO `genres_in_books` VALUES (14,21);
INSERT INTO `genres_in_books` VALUES (7,22);
INSERT INTO `genres_in_books` VALUES (7,23);
INSERT INTO `genres_in_books` VALUES (14,23);
INSERT INTO `genres_in_books` VALUES (15,23);
INSERT INTO `genres_in_books` VALUES (11,24);
INSERT INTO `genres_in_books` VALUES (4,25);
INSERT INTO `genres_in_books` VALUES (8,25);
INSERT INTO `genres_in_books` VALUES (12,25);
INSERT INTO `genres_in_books` VALUES (4,26);
INSERT INTO `genres_in_books` VALUES (8,26);
INSERT INTO `genres_in_books` VALUES (12,26);
INSERT INTO `genres_in_books` VALUES (4,27);
INSERT INTO `genres_in_books` VALUES (8,27);
INSERT INTO `genres_in_books` VALUES (12,27);
INSERT INTO `genres_in_books` VALUES (8,28);
INSERT INTO `genres_in_books` VALUES (8,29);
INSERT INTO `genres_in_books` VALUES (8,30);
INSERT INTO `genres_in_books` VALUES (11,31);
INSERT INTO `genres_in_books` VALUES (11,32);
INSERT INTO `genres_in_books` VALUES (11,33);
INSERT INTO `genres_in_books` VALUES (2,34);
INSERT INTO `genres_in_books` VALUES (2,35);
INSERT INTO `genres_in_books` VALUES (10,36);
INSERT INTO `genres_in_books` VALUES (15,36);
INSERT INTO `genres_in_books` VALUES (10,37);
INSERT INTO `genres_in_books` VALUES (10,38);
INSERT INTO `genres_in_books` VALUES (15,38);
INSERT INTO `genres_in_books` VALUES (10,39);
INSERT INTO `genres_in_books` VALUES (10,40);
INSERT INTO `genres_in_books` VALUES (10,41);
INSERT INTO `genres_in_books` VALUES (15,41);
INSERT INTO `genres_in_books` VALUES (10,42);
INSERT INTO `genres_in_books` VALUES (10,43);
INSERT INTO `genres_in_books` VALUES (10,44);
INSERT INTO `genres_in_books` VALUES (10,45);
INSERT INTO `genres_in_books` VALUES (10,46);
INSERT INTO `genres_in_books` VALUES (10,47);
INSERT INTO `genres_in_books` VALUES (4,48);
INSERT INTO `genres_in_books` VALUES (8,48);
INSERT INTO `genres_in_books` VALUES (4,49);
INSERT INTO `genres_in_books` VALUES (8,49);
INSERT INTO `genres_in_books` VALUES (7,50);
INSERT INTO `genres_in_books` VALUES (11,50);
INSERT INTO `genres_in_books` VALUES (4,51);
INSERT INTO `genres_in_books` VALUES (12,51);
INSERT INTO `genres_in_books` VALUES (4,52);
INSERT INTO `genres_in_books` VALUES (12,52);
INSERT INTO `genres_in_books` VALUES (4,53);
INSERT INTO `genres_in_books` VALUES (12,53);
INSERT INTO `genres_in_books` VALUES (4,54);
INSERT INTO `genres_in_books` VALUES (12,54);
INSERT INTO `genres_in_books` VALUES (4,55);
INSERT INTO `genres_in_books` VALUES (12,55);
INSERT INTO `genres_in_books` VALUES (12,56);
INSERT INTO `genres_in_books` VALUES (12,57);
INSERT INTO `genres_in_books` VALUES (12,58);
INSERT INTO `genres_in_books` VALUES (9,59);
INSERT INTO `genres_in_books` VALUES (13,59);
INSERT INTO `genres_in_books` VALUES (1,60);
INSERT INTO `genres_in_books` VALUES (9,60);
INSERT INTO `genres_in_books` VALUES (13,60);
INSERT INTO `genres_in_books` VALUES (9,61);
INSERT INTO `genres_in_books` VALUES (1,62);
INSERT INTO `genres_in_books` VALUES (1,63);
INSERT INTO `genres_in_books` VALUES (1,64);
INSERT INTO `genres_in_books` VALUES (1,65);
INSERT INTO `genres_in_books` VALUES (1,66);
INSERT INTO `genres_in_books` VALUES (13,66);
INSERT INTO `genres_in_books` VALUES (14,67);
INSERT INTO `genres_in_books` VALUES (15,67);
INSERT INTO `genres_in_books` VALUES (7,68);
INSERT INTO `genres_in_books` VALUES (14,68);
INSERT INTO `genres_in_books` VALUES (9,69);
INSERT INTO `genres_in_books` VALUES (9,70);
INSERT INTO `genres_in_books` VALUES (11,88);
INSERT INTO `genres_in_books` VALUES (4,90);
INSERT INTO `genres_in_books` VALUES (11,90);
INSERT INTO `genres_in_books` VALUES (12,90);
INSERT INTO `genres_in_books` VALUES (11,92);
INSERT INTO `genres_in_books` VALUES (11,93);
INSERT INTO `genres_in_books` VALUES (12,93);
/*!40000 ALTER TABLE `genres_in_books` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed
