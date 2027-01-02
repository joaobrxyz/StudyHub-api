package com.example.studyhub.service;

import com.example.studyhub.dto.CalcularTriDTO;
import com.example.studyhub.dto.NotaTriDTO;
import com.example.studyhub.model.CalculoTri;
import com.example.studyhub.model.Questao;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.CalculoTriRepository;
import com.example.studyhub.repository.QuestaoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriServiceTest {

    private final Map<String, CalculoTri> banco = new LinkedHashMap<>();
    private final TriService service = service();

    @Test
    void deGracaValeUmaProvaDeCadaDia() {
        Usuario usuario = usuario(false);
        NotaTriDTO nota = service.calcular(pedido(2025, 1, "azul", "A".repeat(45) + "B".repeat(45)), usuario);
        assertEquals(2, nota.areas().size());
        assertTrue(nota.totalErros() > 1);
        assertEquals(1, nota.erros().size());
        assertEquals(0, nota.temas().size());
        assertTrue(nota.totalTemas() > 0);

        service.calcular(pedido(2025, 1, "azul", "A".repeat(90)), usuario); // A mesma prova pode ser corrigida
        service.calcular(pedido(2024, 2, "azul", "A".repeat(90)), usuario);
        assertThrows(ResponseStatusException.class,
                () -> service.calcular(pedido(2024, 1, "azul", "A".repeat(90)), usuario));
        assertEquals(2, service.historico(usuario).size());
    }

    @Test
    void premiumVeTodosOsErrosDoMaisCaroAoMaisBarato() {
        Usuario usuario = usuario(true);
        NotaTriDTO nota = service.calcular(pedido(2025, 2, "azul", "AB".repeat(45)), usuario);
        assertEquals(nota.totalErros(), nota.erros().size());
        assertEquals(nota.totalTemas(), nota.temas().size());
        for (int i = 1; i < nota.erros().size(); i++) {
            assertTrue(nota.erros().get(i - 1).pontos() >= nota.erros().get(i).pontos());
        }
        assertTrue(nota.erros().stream().allMatch(e -> e.pontos() >= 0));
        service.calcular(pedido(2024, 2, "azul", "A".repeat(90)), usuario);
        assertEquals(2, service.historico(usuario).size());
    }

    @Test
    void aCorNaoMudaANota() {
        String azul = "A".repeat(20) + "B".repeat(70);
        String verde = new StringBuilder(azul).reverse().toString();
        assertEquals(service.calcular(pedido(2025, 2, "azul", azul), usuario(true)).areas(),
                service.calcular(pedido(2025, 2, "verde", verde), usuario(true)).areas().stream()
                        .sorted((a, b) -> a.codigo().compareTo(b.codigo())).toList());
    }

    @Test
    void recusaPedidoIncompleto() {
        Usuario usuario = usuario(true);
        for (CalcularTriDTO pedido : List.of(pedido(2025, 1, "azul", "-".repeat(90)), pedido(2025, 1, "azul", "ABC"),
                pedido(2025, 3, "azul", "A".repeat(90)), pedido(2011, 1, "azul", "A".repeat(90)),
                pedido(2025, 1, "roxa", "A".repeat(90)))) {
            assertThrows(ResponseStatusException.class, () -> service.calcular(pedido, usuario));
        }
        assertTrue(banco.isEmpty());
    }

    private static CalcularTriDTO pedido(int ano, int dia, String cor, String respostas) {
        return new CalcularTriDTO(ano, dia, cor, "ingles", respostas);
    }

    private static Usuario usuario(boolean premium) {
        Usuario usuario = new Usuario();
        usuario.setPremium(premium);
        usuario.setId("u");
        return usuario;
    }

    /** Um ano com todas as respostas A. A prova verde é a azul de trás para a frente, dentro de cada dia. */
    private static List<Questao> acervo(String endereco) {
        List<Questao> questoes = new ArrayList<>();
        for (int n = 1; n <= 180; n++) {
            int naVerde = n <= 90 ? 91 - n : 271 - n;
            for (String lingua : n <= 5 ? List.of("-ingles", "-espanhol") : List.of("")) {
                Questao q = new Questao();
                q.setId(n + lingua);
                q.setSlug(endereco + "questao-" + n + lingua + "-prova-azul");
                q.setNumeros(Map.of("azul", n, "verde", naVerde));
                q.setResposta("0");
                q.setDisciplina(n <= 45 ? "Linguagens, Códigos e suas Tecnologias" : n <= 90
                        ? "Ciências Humanas e suas Tecnologias" : n <= 135
                        ? "Ciências da Natureza e suas Tecnologias" : "Matemática e suas Tecnologias");
                q.setTopicos(List.of("Área", n <= 45 ? "Língua Portuguesa" : n <= 90 ? "História" : n <= 135 ? "Biologia" : "Matemática",
                        n % 2 == 0 ? "Ecologia" : "Porcentagem"));
                questoes.add(q);
            }
        }
        return questoes;
    }

    private TriService service() {
        try {
            TriService service = new TriService();
            campo(service, "parametros", new ParametrosTri());
            campo(service, "trilhaService", new TrilhaService());
            campo(service, "questaoRepository", Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{QuestaoRepository.class}, (proxy, metodo, args) -> acervo((String) args[0])));
            campo(service, "calculoRepository", Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{CalculoTriRepository.class}, (proxy, metodo, args) -> {
                        if (metodo.getName().equals("save")) {
                            CalculoTri c = (CalculoTri) args[0];
                            banco.put(c.getId(), c);
                            return c;
                        }
                        return List.copyOf(banco.values());
                    }));
            return service;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void campo(Object alvo, String nome, Object valor) throws ReflectiveOperationException {
        Field campo = alvo.getClass().getDeclaredField(nome);
        campo.setAccessible(true);
        campo.set(alvo, valor);
    }
}
