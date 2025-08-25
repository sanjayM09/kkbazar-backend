package com.example.kkBazar.controller.user;

import java.sql.Date;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.example.kkBazar.entity.product.ProductList;
import com.example.kkBazar.entity.user.OrderItemList;
import com.example.kkBazar.repository.addProduct.ProductListRepository;
import com.example.kkBazar.repository.user.OrderItemRepository;
import com.example.kkBazar.service.user.OrderItemListService;

@RestController
@CrossOrigin
public class OrderItemListController {
	
	@Autowired
	private ProductListRepository productListRepository;

	@Autowired
	private OrderItemRepository orderItemRepository;

	@Autowired
	private OrderItemListService orderItemListService;

	private static final Logger logger = LoggerFactory.getLogger(OrderItemController.class);

	@PutMapping("/order/status/{orderItemListId}")
	public ResponseEntity<?> updateOrderStatus(@PathVariable("orderItemListId") Long orderItemListId,
			@RequestBody OrderItemList requestBody) {

		try {
			long id = requestBody.getUserOrderId();
			List<Map<String, Object>> existingItemWithInvoice = orderItemRepository.getQualifications28888(id);

			if (existingItemWithInvoice.isEmpty()) {
				logger.warn("No invoice entry found for orderItemListId: {}", orderItemListId);
				return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invoice entry is not allowed.");
			}

			OrderItemList existingOrderItemList = orderItemListService.findById(orderItemListId);
			if (existingOrderItemList == null) {
				logger.warn("OrderItemList not found for orderItemListId: {}", orderItemListId);
				return ResponseEntity.notFound().build();
			}

			if (existingOrderItemList.getOrderStatus().equals("returnRequestPending")
					|| existingOrderItemList.getOrderStatus().equals("returnAccepted")
					|| existingOrderItemList.getOrderStatus().equals("returnRejected")) {
				return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("The product is already in return and cannot be delivered");
			}

			existingOrderItemList.setOrderStatus(requestBody.getOrderStatus());
			if ("delivered".equals(existingOrderItemList.getOrderStatus())) {
				existingOrderItemList.setDelivered(true);
				existingOrderItemList.setConfirmed(false);
				existingOrderItemList.setPending(false);
				existingOrderItemList.setDeliveredDate(LocalDate.now());
			} else if ("confirmed".equals(existingOrderItemList.getOrderStatus())) {
				existingOrderItemList.setConfirmed(true);
				existingOrderItemList.setDelivered(false);
				existingOrderItemList.setPending(false);
			} else {
				existingOrderItemList.setCancelled(false);
				existingOrderItemList.setConfirmed(false);
				existingOrderItemList.setDelivered(false);
				existingOrderItemList.setPending(false);
			}

			orderItemListService.SaveOrderItemListDetails(existingOrderItemList);

			logger.info("Order status updated for orderItemListId: {}", orderItemListId);
			return ResponseEntity.ok(existingOrderItemList);

		}  catch (Exception e) {
			logger.error("Error updating order status for orderItemListId: {}", orderItemListId, e);
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("An error occurred while updating the order status.");
		}
	}

	@PutMapping("/orderStatus/{orderItemListId}")
	public ResponseEntity<?> updateOrderStatus2(@PathVariable("orderItemListId") Long orderItemListId,
	                                           @RequestBody OrderItemList requestBody) {

	    try {
	        OrderItemList existingOrderItemList = orderItemListService.findById(orderItemListId);
	        if (existingOrderItemList == null) {
	            return ResponseEntity.notFound().build();
	        }

	        if ("cancelled".equals(existingOrderItemList.getOrderStatus())) {
	            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                    .body("Your order is already cancelled and cannot be changed");
	        }

	        existingOrderItemList.setReason(requestBody.getReason());
	        existingOrderItemList.setOrderStatus(requestBody.getOrderStatus());

	        if ("cancelled".equals(existingOrderItemList.getOrderStatus())) {
	            ProductList product = productListRepository.findById(existingOrderItemList.getProductListId()).orElse(null);
	            if (product == null) {
	                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Product not found.");
	            }

	            double newQuantity = product.getQuantity() + existingOrderItemList.getQuantity();
	            product.setQuantity(newQuantity);

	            productListRepository.save(product);

	            existingOrderItemList.setCancelled(true);
	            existingOrderItemList.setDelivered(false);
	            existingOrderItemList.setReturnPending(false);
	            existingOrderItemList.setConfirmed(false);
	        } else {
	            existingOrderItemList.setCancelled(false);
	        }

	        orderItemListService.SaveOrderItemListDetails(existingOrderItemList);

	        return ResponseEntity.ok("Your order has been cancelled successfully.");
	    } catch (Exception e) {
	        e.printStackTrace();
	        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to cancel order.");
	    }
	}


	
	
	
	@PutMapping("/orderStatus/edit/{id}")
	public ResponseEntity<Map<String, Object>> updateOrderStatus1(@PathVariable("id") Long orderItemListId,
			@RequestBody OrderItemList orderItemList) {
		try {
			OrderItemList existingOrder = orderItemListService.findById(orderItemListId);

			if (existingOrder == null) {
				return ResponseEntity.notFound().build();
			}

			if (existingOrder.isCancelled()) {
				Map<String, Object> alreadyCancelledResponse = new HashMap<>();
				alreadyCancelledResponse.put("message", "Your order is already cancelled.");
				return ResponseEntity.badRequest().body(alreadyCancelledResponse);
			}
			existingOrder.setCancelled(orderItemList.isCancelled());
			orderItemListService.SaveOrderItemListDetails(existingOrder);

			Map<String, Object> successResponse = new HashMap<>();
			successResponse.put("message", "Your order cancelled successfully.");

			return ResponseEntity.ok(successResponse);
		} catch (Exception e) {
			Map<String, Object> errorResponse = new HashMap<>();
			errorResponse.put("message", "Failed to order cancelled.");
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
		}
	}
}
