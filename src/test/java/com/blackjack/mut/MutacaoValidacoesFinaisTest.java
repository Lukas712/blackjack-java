
package com.blackjack.mut;

import com.blackjack.domain.bet.Aposta;
import com.blackjack.domain.bet.Banca;
import com.blackjack.domain.card.Carta;
import com.blackjack.domain.card.Naipe;
import com.blackjack.domain.card.Valor;
import com.blackjack.domain.hand.Mao;
import com.blackjack.domain.player.Banqueiro;
import com.blackjack.domain.player.Jogador;
import com.blackjack.domain.player.JogadorHumano;
import com.blackjack.round.JogoDeBlackjack;
import com.blackjack.testsupport.ConsoleDeTeste;
import com.blackjack.testsupport.ProvedorDeDecisaoRoteirizado;
import com.blackjack.ui.ProvedorDeDecisaoConsole;
import com.blackjack.ui.VisaoDoJogo;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class MutacaoValidacoesFinaisTest {

    private Carta carta(Valor valor) {
        return new Carta(Naipe.COPAS, valor);
    }

    @Test
    public void maoExigeApostaENaoAceitaCartasNulas() {
        Carta oito = carta(Valor.OITO);

        NullPointerException semAposta =
                assertThrows(NullPointerException.class,
                    () -> Mao.distribuirInicial(oito, oito, null));
        assertEquals("aposta", semAposta.getMessage());

        NullPointerException semCarta =
                assertThrows(NullPointerException.class,
                    () -> Mao.distribuirInicial(
                        null, oito, new Aposta(10)));
        assertEquals("carta", semCarta.getMessage());

        Mao mao = Mao.distribuirInicial(
                oito, oito, new Aposta(10));
        NullPointerException cartaAdicionada =
                assertThrows(NullPointerException.class,
                    () -> mao.adicionarCarta(null));
        assertEquals("carta", cartaAdicionada.getMessage());
        assertEquals(2, mao.cartas().size());
    }

    @Test
    public void naoPermiteDividirMaoParadaMesmoComPar() {
        Mao mao = Mao.distribuirInicial(
                carta(Valor.OITO), carta(Valor.OITO),
                new Aposta(10));
        mao.parar();

        assertThrows(IllegalStateException.class,
                () -> mao.dividir());
        assertEquals(2, mao.cartas().size());
    }

    @Test
    public void jogadorNaoAceitaMaoOuApostaDeSeguroNulas() {
        JogadorHumano jogador = new JogadorHumano(
                "Ana", new Banca(100),
                new ProvedorDeDecisaoRoteirizado());

        assertEquals("maoInicial",
                assertThrows(NullPointerException.class,
                    () -> jogador.iniciarNovaRodada(null))
                    .getMessage());

        assertEquals("mao",
                assertThrows(NullPointerException.class,
                    () -> jogador.adicionarMao(null))
                    .getMessage());

        assertEquals("aposta",
                assertThrows(NullPointerException.class,
                    () -> jogador.apostarSeguro(null))
                    .getMessage());
    }

    @Test
    public void provedorConsoleRejeitaDependenciasNulas() {
        ConsoleDeTeste console = new ConsoleDeTeste("7\n");
        VisaoDoJogo visao =
                visaoQueConfereListaImutavel(new boolean[1]);

        assertEquals("visao",
                assertThrows(NullPointerException.class,
                    () -> new ProvedorDeDecisaoConsole(
                        null, console.entrada()))
                    .getMessage());

        assertEquals("entrada",
                assertThrows(NullPointerException.class,
                    () -> new ProvedorDeDecisaoConsole(
                        visao, null))
                    .getMessage());

        assertEquals(7,
                new ProvedorDeDecisaoConsole(
                    visao, console.entrada())
                    .escolherValorDoSeguro(10));
    }

    private VisaoDoJogo visaoQueConfereListaImutavel(
            boolean[] resumoExibido) {

        return (VisaoDoJogo) Proxy.newProxyInstance(
                VisaoDoJogo.class.getClassLoader(),
                new Class<?>[]{VisaoDoJogo.class},
                (proxy, metodo, argumentos) -> {
                    if ("exibirResumoDoJogo"
                            .equals(metodo.getName())) {

                        @SuppressWarnings("unchecked")
                        List<Jogador> jogadores =
                                (List<Jogador>) argumentos[1];

                        assertThrows(
                                UnsupportedOperationException.class,
                                () -> jogadores.clear());

                        resumoExibido[0] = true;
                    }
                    return null;
                });
    }

    @Test
    public void resumoRecebeListaImutavelDeJogadores() {
        boolean[] resumoExibido = {false};
        VisaoDoJogo visao =
                visaoQueConfereListaImutavel(resumoExibido);

        JogoDeBlackjack jogo = new JogoDeBlackjack(
                Collections.<Jogador>emptyList(),
                Collections.<Jogador, Aposta>emptyMap(),
                visao,
                new ConsoleDeTeste("").entrada(),
                () -> {
                    throw new AssertionError(
                        "Nao deve montar baralho");
                });

        jogo.iniciar();

        assertEquals(0, jogo.rodadasJogadas());
        assertTrue(resumoExibido[0]);
    }

    @Test
    public void banqueiroNaoPossuiSaldoProprioParaApostas() {
        assertEquals(0, new Banqueiro().banca().saldo());
    }

    @Test
    public void apostaNaoEhIgualAObjetosDeOutroTipo() {
        Aposta aposta = new Aposta(10);
        assertFalse(aposta.equals(null));
        assertFalse(aposta.equals("10"));
        assertFalse(aposta.equals(new Aposta(11)));
    }
}
