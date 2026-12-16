-- =====================================================================
--  EFT Desarrollo Cloud Native - Grupo 27
--  Script 3: consultas utiles para la presentacion
-- =====================================================================

-- Eventos disponibles
SELECT ID, NOMBRE, FECHA, PRECIO, LUGAR, ENTRADAS_DISPONIBLES
  FROM EVENTOS
 WHERE FECHA > SYSTIMESTAMP
 ORDER BY FECHA;

-- Resumen de compras (detalle del evento, entradas, precio unitario y total)
SELECT C.ID AS COMPRA, E.NOMBRE AS EVENTO, E.FECHA AS FECHA_EVENTO, C.USUARIO,
       C.CANTIDAD, C.PRECIO_UNITARIO, C.TOTAL, C.ESTADO, C.S3_KEY
  FROM COMPRAS C
  JOIN EVENTOS E ON E.ID = C.EVENTO_ID
 ORDER BY C.ID DESC;

-- Mensajes consumidos desde la cola 1 (RabbitMQ) y guardados por el consumidor
SELECT ID, OPERACION, COMPRA_ID, TICKET_ID, EVENTO, USUARIO, CANTIDAD, TOTAL, FECHA_PROCESADO
  FROM TICKETS_PROCESADOS
 ORDER BY ID DESC;

-- Ventas por evento (solo compras confirmadas por el consumidor)
SELECT E.NOMBRE AS EVENTO, COUNT(C.ID) AS COMPRAS, NVL(SUM(C.CANTIDAD), 0) AS ENTRADAS,
       NVL(SUM(C.TOTAL), 0) AS MONTO_TOTAL
  FROM EVENTOS E
  LEFT JOIN COMPRAS C ON C.EVENTO_ID = E.ID AND C.ESTADO = 'CONFIRMADA'
 GROUP BY E.NOMBRE
 ORDER BY MONTO_TOTAL DESC;
