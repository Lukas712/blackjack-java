
package com.blackjack.mut;

import com.blackjack.domain.action.Acao;
import com.blackjack.domain.action.AvaliadorDeAcoes;
import com.blackjack.domain.action.ContextoDoJogo;
import com.blackjack.domain.bet.Aposta;
import com.blackjack.domain.bet.Banca;
import com.blackjack.domain.card.Carta;
import com.blackjack.domain.card.Naipe;
import com.blackjack.domain.card.Valor;
import com.blackjack.domain.deck.Baralho;
import com.blackjack.domain.hand.EstadoMao;
import com.blackjack.domain.hand.Mao;
import com.blackjack.domain.hand.Pontuacao;
import com.blackjack.domain.player.JogadorHumano;
import com.blackjack.testsupport.ProvedorDeDecisaoRoteirizado;
import org.junit.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import static org.junit.Assert.*;

public class MutacaoDominioTest {

    private static Carta carta(Valor valor) {
        return new Carta(Naipe.COPAS, valor);
    }

    @Test
    public void mut01_mensagensDeValidacaoDaBancaSaoObservaveis() {
        assertEquals("O saldo inicial nao pode ser negativo: -7",
                assertThrows(IllegalArgumentException.class,
                    () -> new Banca(-7)).getMessage());

        Banca banca = new Banca(10);

        assertEquals("Valor de saque nao pode ser negativo: -3",
                assertThrows(IllegalArgumentException.class,
                    () -> banca.sacar(-3)).getMessage());

        assertEquals("Saldo insuficiente: saldo=10, solicitado=11",
                assertThrows(IllegalStateException.class,
                    () -> banca.sacar(11)).getMessage());

        assertEquals("Valor de deposito nao pode ser negativo: -2",
                assertThrows(IllegalArgumentException.class,
                    () -> banca.depositar(-2)).getMessage());

        assertEquals(10, banca.saldo());
    }

    @Test
    public void mut02_saqueZeroESaqueIntegralPreservamOsLimites() {
        Banca banca = new Banca(19);
        banca.sacar(0);
        assertEquals(19, banca.saldo());

        banca.sacar(19);
        assertEquals(0, banca.saldo());
        assertFalse(banca.possuiPeloMenos(1));
    }

    @Test
    public void mut03_apostaValidaValorHashERejeicao() {
        assertEquals("O valor da aposta deve ser positivo: 0",
                assertThrows(IllegalArgumentException.class,
                    () -> new Aposta(0)).getMessage());

        Aposta aposta = new Aposta(37);
        assertEquals(37, aposta.valor());
        assertEquals(37, aposta.hashCode());
        assertTrue(aposta.equals(new Aposta(37)));
        assertFalse(aposta.equals(new Aposta(38)));
    }

    @Test
    public void mut04_hashDaCartaDeveRefletirNaipeEValor() {
        Carta carta = new Carta(Naipe.OUROS, Valor.REI);

        assertEquals(
            Objects.hash(Naipe.OUROS, Valor.REI),
            carta.hashCode()
        );

        assertFalse(carta.equals(
            new Carta(Naipe.COPAS, Valor.REI)
        ));

        assertFalse(carta.equals(
            new Carta(Naipe.OUROS, Valor.DAMA)
        ));
    }

    @Test
    public void mut05_hashDaPontuacaoEFlagSuave() {
        Pontuacao suave = new Pontuacao(17, true);
        Pontuacao dura = new Pontuacao(17, false);

        assertTrue(suave.suave());
        assertFalse(dura.suave());

        assertEquals(
            Objects.hash(17, true),
            suave.hashCode()
        );

        assertEquals(
            Objects.hash(17, false),
            dura.hashCode()
        );

        assertFalse(suave.equals(dura));
    }

    @Test
    public void mut06_hashDoContextoDeveCorresponderAoDaCarta() {
        Carta carta = carta(Valor.AS);
        ContextoDoJogo contexto = new ContextoDoJogo(carta);

        assertEquals(carta.hashCode(), contexto.hashCode());
        assertTrue(contexto.banqueiroMostraAs());

        assertFalse(
            new ContextoDoJogo(carta(Valor.REI))
                .banqueiroMostraAs()
        );
    }

    @Test
    public void mut07_maoDivididaNaoPodeSerDivididaNovamente() {
        Mao principal = Mao.distribuirInicial(
            carta(Valor.OITO),
            carta(Valor.OITO),
            new Aposta(20)
        );

        assertFalse(principal.veioDeDivisao());

        Mao segunda = principal.dividir();

        assertTrue(principal.veioDeDivisao());
        assertTrue(segunda.veioDeDivisao());

        principal.adicionarCarta(carta(Valor.OITO));
        segunda.adicionarCarta(carta(Valor.OITO));

        assertFalse(principal.podeDividir());
        assertFalse(segunda.podeDividir());
        assertFalse(principal.ehBlackjackNatural());
    }

    @Test
    public void mut08_doubleEstouradoContinuaEstourado() {
        Mao mao = Mao.distribuirInicial(
            carta(Valor.DEZ),
            carta(Valor.SEIS),
            new Aposta(10)
        );

        mao.dobrar(carta(Valor.REI));

        assertEquals(EstadoMao.ESTOURADA, mao.estado());
        assertTrue(mao.estaDobrada());
        assertEquals(20, mao.aposta().get().valor());
        assertEquals(26, mao.pontuacaoAtual().valor());
    }

    @Test
    public void mut09_colecaoDeCartasNaoPermiteAlteracaoExterna() {
        Mao mao = Mao.distribuirInicial(
            carta(Valor.SETE),
            carta(Valor.NOVE),
            new Aposta(10)
        );

        assertThrows(
            UnsupportedOperationException.class,
            () -> mao.cartas().clear()
        );

        assertEquals(2, mao.cartas().size());
    }

    @Test
    public void mut10_mensagemDeErroDeMaoEncerrada() {
        Mao mao = Mao.distribuirInicial(
            carta(Valor.DEZ),
            carta(Valor.SEIS),
            new Aposta(10)
        );

        mao.parar();

        assertEquals(
            "A mao nao esta mais ativa (estado atual: PARADA).",
            assertThrows(
                IllegalStateException.class,
                () -> mao.adicionarCarta(carta(Valor.TRES))
            ).getMessage()
        );
    }

    @Test
    public void mut11_listaDeMaosDoJogadorEhImutavel() {
        JogadorHumano jogador = new JogadorHumano(
            "Ana",
            new Banca(100),
            new ProvedorDeDecisaoRoteirizado()
        );

        jogador.iniciarNovaRodada(
            Mao.distribuirInicial(
                carta(Valor.DEZ),
                carta(Valor.SEIS),
                new Aposta(10)
            )
        );

        assertThrows(
            UnsupportedOperationException.class,
            () -> jogador.maos().clear()
        );

        assertEquals(1, jogador.maos().size());
    }

    @Test
    public void mut12_seguroDeUmaRodadaNaoVazaParaAProxima() {
        JogadorHumano jogador = new JogadorHumano(
            "Ana",
            new Banca(100),
            new ProvedorDeDecisaoRoteirizado()
        );

        jogador.iniciarNovaRodada(
            Mao.distribuirInicial(
                carta(Valor.DEZ),
                carta(Valor.SEIS),
                new Aposta(10)
            )
        );

        jogador.apostarSeguro(new Aposta(5));
        assertEquals(
            5,
            jogador.apostaDeSeguro().get().valor()
        );

        jogador.iniciarNovaRodada(
            Mao.distribuirInicial(
                carta(Valor.OITO),
                carta(Valor.SETE),
                new Aposta(10)
            )
        );

        assertFalse(jogador.apostaDeSeguro().isPresent());
    }

    @Test
    public void mut13_listaDeAcoesEhImutavel() {
        Mao mao = Mao.distribuirInicial(
            carta(Valor.OITO),
            carta(Valor.OITO),
            new Aposta(20)
        );

        Set<Acao> acoes =
            new AvaliadorDeAcoes().acoesDaMao(
                mao,
                new Banca(100)
            );

        assertEquals(
            EnumSet.of(
                Acao.PARAR,
                Acao.PEDIR_CARTA,
                Acao.DOBRAR,
                Acao.DIVIDIR
            ),
            acoes
        );

        assertThrows(
            UnsupportedOperationException.class,
            () -> acoes.clear()
        );
    }

    @Test
    public void mut14_valorMaximoDoSeguroENecessidadeDeSaldo() {
        AvaliadorDeAcoes avaliador = new AvaliadorDeAcoes();

        assertEquals(
            21,
            avaliador.valorMaximoDoSeguro(43)
        );

        assertTrue(avaliador.seguroDisponivel(
            carta(Valor.AS),
            new Banca(21),
            43
        ));

        assertFalse(avaliador.seguroDisponivel(
            carta(Valor.AS),
            new Banca(20),
            43
        ));

        assertFalse(avaliador.seguroDisponivel(
            carta(Valor.NOVE),
            new Banca(21),
            43
        ));
    }

    @Test
    public void mut15_tamanhoDoBaralhoDiminuiUmaCartaPorCompra() {
        Baralho baralho = Baralho.baralhoOrdenado(
            Arrays.asList(
                carta(Valor.TRES),
                carta(Valor.QUATRO)
            )
        );

        assertEquals(2, baralho.cartasRestantes());
        assertEquals(
            Valor.TRES,
            baralho.comprar().valor()
        );
        assertEquals(1, baralho.cartasRestantes());

        assertEquals(
            Valor.QUATRO,
            baralho.comprar().valor()
        );
        assertEquals(0, baralho.cartasRestantes());
    }

    @Test
    public void mut16_constructorDoJogadorRejeitaDependenciasNulas() {
        Banca banca = new Banca(10);
        ProvedorDeDecisaoRoteirizado provedor =
            new ProvedorDeDecisaoRoteirizado();

        assertThrows(
            NullPointerException.class,
            () -> new JogadorHumano(null, banca, provedor)
        );

        assertThrows(
            NullPointerException.class,
            () -> new JogadorHumano("Ana", null, provedor)
        );

        assertThrows(
            NullPointerException.class,
            () -> new JogadorHumano("Ana", banca, null)
        );
    }
}
