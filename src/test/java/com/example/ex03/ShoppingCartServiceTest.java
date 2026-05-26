package com.example.ex03;

import com.example.ex03.model.CartItem;
import com.example.ex03.model.Product;
import com.example.ex03.model.ShoppingCart;
import com.example.ex03.repository.CartRepository;
import com.example.ex03.repository.ProductRepository;
import com.example.ex03.service.ShoppingCartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    @InjectMocks
    private ShoppingCartService shoppingCartService;

    private ShoppingCart mockCart;
    private Product mockProduct;

    @BeforeEach
    void setUp() {
        mockCart = new ShoppingCart("USER_100");
        mockCart.setItems(new ArrayList<>());
        mockProduct = new Product("PROD_01", "Laptop Gaming", 15000000.0, 10);
    }

    @Test
    @DisplayName("Thêm SP thành công vào giỏ hàng đã có sẵn")
    void shouldAddProductToExistingCartSuccessfully() {
        when(cartRepository.findByUserId("USER_100")).thenReturn(Optional.of(mockCart));
        when(productRepository.findById("PROD_01")).thenReturn(Optional.of(mockProduct));

        shoppingCartService.addProductToCart("USER_100", "PROD_01", 2);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertThat(savedCart.getItems()).hasSize(1);
        assertThat(savedCart.getItems().get(0).getQuantity()).isEqualTo(2);
        assertThat(savedCart.getTotalPrice()).isEqualTo(30000000.0);
    }

    @Test
    @DisplayName("Tự động tạo giỏ hàng mới khi chưa có và thêm SP")
    void shouldCreateNewCartAndAddProduct_WhenCartDoesNotExist() {
        when(cartRepository.findByUserId("USER_200")).thenReturn(Optional.empty());
        when(productRepository.findById("PROD_01")).thenReturn(Optional.of(mockProduct));

        shoppingCartService.addProductToCart("USER_200", "PROD_01", 1);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertThat(savedCart.getUserId()).isEqualTo("USER_200");
        assertThat(savedCart.getItems()).hasSize(1);
    }

    @Test
    @DisplayName("Báo lỗi khi thêm sản phẩm không tồn tại")
    void shouldThrowException_WhenAddingNonExistentProduct() {
        when(productRepository.findById("PROD_INVALID")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shoppingCartService.addProductToCart("USER_100", "PROD_INVALID", 1))
                .isInstanceOf(IllegalArgumentException.class);

        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Báo lỗi khi số lượng thêm vượt quá tồn kho")
    void shouldThrowException_WhenAddingMoreThanStock() {
        // CHỈ CẦN MOCK TÌM SẢN PHẨM: Vì code sẽ kiểm tra số lượng và văng lỗi ngay bước này
        when(productRepository.findById("PROD_01")).thenReturn(Optional.of(mockProduct));

        // Thực thi và kiểm tra ngoại lệ
        assertThatThrownBy(() -> shoppingCartService.addProductToCart("USER_100", "PROD_01", 15))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock"); // Có thể thêm dòng này để test chặt chẽ hơn

        // Đảm bảo hàm save không bao giờ được gọi
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Cập nhật số lượng thành công và tính lại giá")
    void shouldUpdateQuantityAndRecalculatePriceSuccessfully() {
        mockCart.getItems().add(new CartItem("PROD_01", 2, 10000000.0));
        when(cartRepository.findByUserId("USER_100")).thenReturn(Optional.of(mockCart));
        when(productRepository.findById("PROD_01")).thenReturn(Optional.of(mockProduct));

        shoppingCartService.updateProductQuantity("USER_100", "PROD_01", 5);

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertThat(savedCart.getItems().get(0).getQuantity()).isEqualTo(5);
        assertThat(savedCart.getTotalPrice()).isEqualTo(75000000.0);
    }

    @Test
    @DisplayName("Cập nhật thất bại do tồn kho đã bị giảm bởi giao dịch khác")
    void shouldFailUpdate_WhenStockReducedByAnotherUserConcurrently() {
        mockCart.getItems().add(new CartItem("PROD_01", 5, 15000000.0));
        when(cartRepository.findByUserId("USER_100")).thenReturn(Optional.of(mockCart));

        Product concurrentProductState = new Product("PROD_01", "Laptop Gaming", 15000000.0, 6);
        when(productRepository.findById("PROD_01")).thenReturn(Optional.of(concurrentProductState));

        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity("USER_100", "PROD_01", 8))
                .isInstanceOf(IllegalStateException.class);

        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("Báo lỗi khi số lượng update không hợp lệ")
    void shouldThrowException_WhenUpdateQuantityIsZeroOrNegative() {
        assertThatThrownBy(() -> shoppingCartService.updateProductQuantity("USER_100", "PROD_01", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Xóa sản phẩm thành công khỏi giỏ hàng")
    void shouldRemoveProductSuccessfully() {
        mockCart.getItems().add(new CartItem("PROD_01", 2, 15000000.0));
        mockCart.getItems().add(new CartItem("PROD_02", 1, 500000.0));

        when(cartRepository.findByUserId("USER_100")).thenReturn(Optional.of(mockCart));
        when(productRepository.findById("PROD_02")).thenReturn(Optional.of(new Product("PROD_02", "Mouse", 500000.0, 50)));

        shoppingCartService.removeProductFromCart("USER_100", "PROD_01");

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertThat(savedCart.getItems()).hasSize(1);
        assertThat(savedCart.getItems().get(0).getProductId()).isEqualTo("PROD_02");
    }

    @Test
    @DisplayName("Xóa thành công ngay cả khi sản phẩm gốc đã bị xóa khỏi DB")
    void shouldRemoveProductGracefully_EvenIfProductDeletedFromSystem() {
        mockCart.getItems().add(new CartItem("PROD_DELETED", 1, 100.0));
        when(cartRepository.findByUserId("USER_100")).thenReturn(Optional.of(mockCart));
        lenient().when(productRepository.findById("PROD_DELETED")).thenReturn(Optional.empty());

        shoppingCartService.removeProductFromCart("USER_100", "PROD_DELETED");

        ArgumentCaptor<ShoppingCart> cartCaptor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(cartCaptor.capture());

        ShoppingCart savedCart = cartCaptor.getValue();
        assertThat(savedCart.getItems()).isEmpty();
    }
}