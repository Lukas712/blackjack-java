
package com.blackjack.mut;

import com.blackjack.domain.action.Acao;
import com.blackjack.domain.bet.Aposta;
import com.blackjack.domain.bet.Banca;
import com.blackjack.domain.card.Valor;
import com.blackjack.domain.deck.Baralho;
import com.blackjack.domain.deck.FabricaDeBaralho;
import com.blackjack.domain.player.Jogador;
import com.blackjack.domain.player.JogadorHumano;
import com.blackjack.result.Resultado;
import com.blackjack.round.JogoDeBlackjack;
import com.blackjack.testsupport.BaralhoDeTeste;
import com.blackjack.testsupport.ConsoleDeTeste;
import com.blackjack.testsupport.ProvedorDeDecisaoRoteirizado;
import com.blackjack.testsupport.VisaoRegistradora;
import com.blackjack.ui.VisaoConsole;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class MutacaoCicloJogoTest {

    private static final class BaralhosFixos
            implements FabricaDeBaralho {

        private final Baralho[] baralhos;
        private int indice;

        BaralhosFixos(Baralho... baralhos) {
            this.baralhos = baralhos;
        }

        @Override
        public Baralho novoBaralho() {
            return baralhos[indice++];
        }
    }

    private static Baralho rodadaVencedora() {
        return BaralhoDeTeste.paraRodada(
            Arrays.asList(Valor.DEZ, Valor.OITO),
            Arrays.asList(Valor.DEZ, Valor.SETE),
            Collections.<Valor>emptyList()
        );
    }

    private static Baralho rodadaPerdedora() {
        return BaralhoDeTeste.paraRodada(
            Arrays.asList(Valor.DEZ, Valor.SEIS),
            Arrays.asList(Valor.DEZ, Valor.SETE),
            Collections.<Valor>emptyList()
        );
    }

    @Test
    public void novaApostaNaSegundaRodadaAlterouPagamentoEPrompt() {
        ConsoleDeTeste console =
            new ConsoleDeTeste("S\n25\nN\n");

        VisaoRegistradora visao = new VisaoRegistradora();

        JogadorHumano jogador = new JogadorHumano(
            "Ana",
            new Banca(100),
            new ProvedorDeDecisaoRoteirizado(
                Acao.PARAR, Acao.PARAR
            )
        );

        JogoDeBlackjack jogo = new JogoDeBlackjack(
            Collections.<Jogador>singletonList(jogador),
            Collections.<Jogador, Aposta>singletonMap(
                jogador, new Aposta(20)
            ),
            visao,
            console.entrada(),
            new BaralhosFixos(
                rodadaVencedora(),
                rodadaPerdedora()
            )
        );

        jogo.iniciar();

        assertEquals(2, jogo.rodadasJogadas());
        assertEquals(95, jogador.banca().saldo());

        assertEquals(
            Arrays.asList(120, 95),
            visao.saldosExibidos()
        );

        assertEquals(
            Arrays.asList(Resultado.VITORIA, Resultado.DERROTA),
            visao.resultadosDeMaos()
        );

        assertEquals(
            100,
            visao.saldosIniciaisDoResumo()
                .get(jogador).intValue()
        );

        assertEquals(2, visao.rodadasDoResumo());

        assertEquals(
            "Deseja jogar outra rodada? (S/N) "
            + "Aposta de Ana (1 a 120, Enter mantem 20): "
            + "Deseja jogar outra rodada? (S/N) ",
            console.saida()
        );

        assertEquals(
            Arrays.asList("", ""),
            visao.mensagens()
        );
    }

    @Test
    public void enterMantemApostaBaseNaSegundaRodada() {
        ConsoleDeTeste console =
            new ConsoleDeTeste("S\n\nN\n");

        VisaoRegistradora visao = new VisaoRegistradora();

        JogadorHumano jogador = new JogadorHumano(
            "Ana",
            new Banca(100),
            new ProvedorDeDecisaoRoteirizado(
                Acao.PARAR, Acao.PARAR
            )
        );

        JogoDeBlackjack jogo = new JogoDeBlackjack(
            Collections.<Jogador>singletonList(jogador),
            Collections.<Jogador, Aposta>singletonMap(
                jogador, new Aposta(20)
            ),
            visao,
            console.entrada(),
            new BaralhosFixos(
                rodadaVencedora(),
                rodadaVencedora()
            )
        );

        jogo.iniciar();

        assertEquals(2, jogo.rodadasJogadas());
        assertEquals(140, jogador.banca().saldo());

        assertEquals(
            Arrays.asList(120, 140),
            visao.saldosExibidos()
        );

        assertTrue(
            console.saida().contains("Enter mantem 20")
        );
    }

    @Test
    public void resumoNoConsolePreservaCabecalhoLinhasEFim()
            throws Exception {

        PrintStream anterior = System.out;
        ByteArrayOutputStream buffer =
            new ByteArrayOutputStream();

        try {
            System.setOut(
                new PrintStream(buffer, true, "UTF-8")
            );

            JogadorHumano jogador = new JogadorHumano(
                "Ana",
                new Banca(80),
                new ProvedorDeDecisaoRoteirizado()
            );

            new VisaoConsole().exibirResumoDoJogo(
                2,
                Collections.<Jogador>singletonList(jogador),
                Collections.<Jogador, Integer>singletonMap(
                    jogador, 100
                )
            );
        } finally {
            System.setOut(anterior);
        }

        String nl = System.lineSeparator();
        String sep = String.join(
            "",
            Collections.nCopies(50, "=")
        );

        assertEquals(
            nl + sep + nl
            + "FIM DE JOGO" + nl
            + "Total de rodadas jogadas: 2" + nl
            + "Saldo final de Ana: 80 fichas" + nl
            + "Ana teve prejuizo de 20 fichas "
            + "(saldo inicial: 100)." + nl
            + sep + nl,
            new String(
                buffer.toByteArray(),
                StandardCharsets.UTF_8
            )
        );
    }
}
