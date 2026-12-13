
package com.blackjack.mut;

import com.blackjack.domain.action.Acao;
import com.blackjack.domain.bet.Aposta;
import com.blackjack.domain.bet.Banca;
import com.blackjack.domain.card.Carta;
import com.blackjack.domain.card.Naipe;
import com.blackjack.domain.card.Valor;
import com.blackjack.domain.hand.Mao;
import com.blackjack.domain.player.Banqueiro;
import com.blackjack.domain.player.Jogador;
import com.blackjack.domain.player.JogadorHumano;
import com.blackjack.result.Resultado;
import com.blackjack.testsupport.ConsoleDeTeste;
import com.blackjack.testsupport.ProvedorDeDecisaoRoteirizado;
import com.blackjack.ui.VisaoConsole;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class MutacaoConsoleTest {

    private PrintStream original;
    private ByteArrayOutputStream bytes;
    private VisaoConsole visao;

    private static final String NL = System.lineSeparator();

    @Before
    public void preparar() throws Exception {
        original = System.out;
        bytes = new ByteArrayOutputStream();

        System.setOut(new PrintStream(bytes, true, "UTF-8"));
        visao = new VisaoConsole();
    }

    @After
    public void restaurar() {
        System.setOut(original);
    }

    private String saida() {
        return new String(
            bytes.toByteArray(),
            StandardCharsets.UTF_8
        );
    }

    private static Carta carta(Valor valor) {
        return new Carta(Naipe.COPAS, valor);
    }

    private static Mao mao(Valor a, Valor b) {
        return Mao.distribuirInicial(
            carta(a),
            carta(b),
            new Aposta(10)
        );
    }

    @Test
    public void mut17_todasAsLinhasDeBoasVindasEInicio() {
        visao.exibirBoasVindas();
        visao.exibirInicioDaRodada(7);

        String separador =
            new String(new char[50]).replace('\0', '=');

        String simples =
            new String(new char[50]).replace('\0', '-');

        assertEquals(
            separador + NL
            + "           BLACKJACK (VINTE E UM)" + NL
            + separador + NL
            + NL + simples + NL
            + "Rodada 7" + NL
            + simples + NL,
            saida()
        );
    }

    @Test
    public void mut18_maoMultiplaSuaveTemSaidaExata() {
        visao.exibirMao(
            "Ana",
            mao(Valor.AS, Valor.SEIS),
            2,
            3
        );

        assertEquals(
            NL + "Ana (mao 2/3): A\u2665 6\u2665 | "
            + "Pontuacao: 17 (suave)" + NL,
            saida()
        );
    }

    @Test
    public void mut19_maoUnicaNaoTemIndice() {
        visao.exibirMao(
            "Ana",
            mao(Valor.DEZ, Valor.SETE),
            1,
            1
        );

        assertEquals(
            NL + "Ana: 10\u2665 7\u2665 | "
            + "Pontuacao: 17" + NL,
            saida()
        );
    }

    @Test
    public void mut20_banqueiroRevelaMaoEEstouroComFormatoExato() {
        Banqueiro banqueiro = new Banqueiro();

        Mao mao = Mao.distribuirInicialDoBanqueiro(
            carta(Valor.DEZ),
            carta(Valor.SEIS)
        );

        mao.adicionarCarta(carta(Valor.REI));
        banqueiro.iniciarNovaRodada(mao);

        visao.exibirMaoFinalDoBanqueiro(banqueiro);

        assertEquals(
            NL + "Banqueiro revela: 10\u2665 6\u2665 K\u2665"
            + " | Pontuacao final: 26 (ESTOUROU)" + NL,
            saida()
        );
    }

    @Test
    public void mut21_ordemDasAcoesIndependeDaOrdemDoConjunto() {
        Set<Acao> invertidas = new LinkedHashSet<>(
            Arrays.asList(
                Acao.SEGURO,
                Acao.DIVIDIR,
                Acao.DOBRAR,
                Acao.PARAR,
                Acao.PEDIR_CARTA
            )
        );

        visao.exibirAcoesDisponiveis(invertidas);

        assertEquals(
            "Acoes disponiveis: [H]it, [S]tand, "
            + "[D]ouble Down, s[P]lit, [I]nsurance" + NL,
            saida()
        );
    }

    @Test
    public void mut22_resultadoDaMaoMostraSaldoEApostaExatos() {
        visao.exibirResultadoDaMao(
            "Ana", 2, 3,
            Resultado.VITORIA, 23, 46
        );

        assertEquals(
            NL + "Ana (mao 2/3): Vitoria (1:1)"
            + " | Aposta: 23"
            + " | Saldo da jogada: +23" + NL,
            saida()
        );
    }

    @Test
    public void mut23_resultadoNaturalEDerrotaExatos() {
        visao.exibirResultadoDaMao(
            "Ana", 1, 1,
            Resultado.VITORIA_BLACKJACK_NATURAL,
            20, 50
        );

        visao.exibirResultadoDaMao(
            "Ana", 1, 1,
            Resultado.DERROTA,
            20, 0
        );

        assertEquals(
            NL + "Ana: BLACKJACK NATURAL! Vitoria (3:2)"
            + " | Aposta: 20"
            + " | Saldo da jogada: +30" + NL
            + NL + "Ana: Derrota"
            + " | Aposta: 20"
            + " | Saldo da jogada: -20" + NL,
            saida()
        );
    }

    @Test
    public void mut24_seguroMostraResultadoCompleto() {
        visao.exibirResultadoDoSeguro(
            "Ana", Resultado.SEGURO_PAGO, 7, 21
        );

        visao.exibirResultadoDoSeguro(
            "Ana", Resultado.SEGURO_PERDIDO, 7, 0
        );

        assertEquals(
            NL + "Ana: Seguro PAGO (2:1)"
            + " | Valor do seguro: 7"
            + " | Saldo do seguro: +14" + NL
            + NL + "Ana: Seguro PERDIDO"
            + " | Valor do seguro: 7"
            + " | Saldo do seguro: -7" + NL,
            saida()
        );
    }

    @Test
    public void mut25_resumoComLucroPrejuizoESaldoIgual() {
        Jogador ana = new JogadorHumano(
            "Ana",
            new Banca(110),
            new ProvedorDeDecisaoRoteirizado()
        );

        Jogador bia = new JogadorHumano(
            "Bia",
            new Banca(85),
            new ProvedorDeDecisaoRoteirizado()
        );

        Jogador caio = new JogadorHumano(
            "Caio",
            new Banca(100),
            new ProvedorDeDecisaoRoteirizado()
        );

        Map<Jogador, Integer> iniciais = new HashMap<>();

        iniciais.put(ana, 100);
        iniciais.put(bia, 100);
        iniciais.put(caio, 100);

        visao.exibirResumoDoJogo(
            3,
            Arrays.asList(ana, bia, caio),
            iniciais
        );

        assertTrue(
            saida().contains(
                "Total de rodadas jogadas: 3" + NL
            )
        );

        assertTrue(
            saida().contains(
                "Saldo final de Ana: 110 fichas" + NL
                + "Ana lucrou 10 fichas "
                + "(saldo inicial: 100)." + NL
            )
        );

        assertTrue(
            saida().contains(
                "Saldo final de Bia: 85 fichas" + NL
                + "Bia teve prejuizo de 15 fichas "
                + "(saldo inicial: 100)." + NL
            )
        );

        assertTrue(
            saida().contains(
                "Saldo final de Caio: 100 fichas" + NL
            )
        );

        assertFalse(saida().contains("Caio lucrou"));
    }

    @Test
    public void mut26_bancaESaidaDaMesaTemMensagensExatas() {
        visao.exibirBanca("Ana", 73);
        visao.exibirJogadorRemovido("Ana");

        assertEquals(
            "Banca de Ana: 73 fichas" + NL
            + "Ana ficou sem banca suficiente "
            + "para a aposta minima e saiu da mesa." + NL,
            saida()
        );
    }

    @Test
    public void mut27_entradaAceitaEspacosEImprimePrompt() {
        ConsoleDeTeste console =
            new ConsoleDeTeste("   7   \n");

        assertEquals(
            7,
            console.entrada()
                .lerApostaDaRodada("Aposta: ", 20, 100)
        );

        assertEquals("Aposta: ", console.saida());
    }

    @Test
    public void mut28_entradaComandosComEspacosEImprimePrompt() {
        ConsoleDeTeste console =
            new ConsoleDeTeste("   hIt   \n");

        assertEquals(
            Acao.PEDIR_CARTA,
            console.entrada().lerAcao(
                new LinkedHashSet<>(
                    Arrays.asList(
                        Acao.PEDIR_CARTA,
                        Acao.PARAR
                    )
                )
            )
        );

        assertEquals(
            "Escolha uma acao: ",
            console.saida()
        );
    }

    @Test
    public void mut29_numeroDeJogadoresValidaExtremosEFormatoDaPergunta() {
        ConsoleDeTeste console =
            new ConsoleDeTeste("  3  \n");

        assertEquals(
            3,
            console.entrada()
                .lerNumeroDeJogadores(1, 3)
        );

        assertEquals(
            "Quantos jogadores (1 a 3)? ",
            console.saida()
        );
    }

    @Test
    public void mut30_seguroTemPromptExatoELeituraTrimada() {
        ConsoleDeTeste console =
            new ConsoleDeTeste("  5  \n");

        assertEquals(
            5,
            console.entrada().lerValorDoSeguro(20)
        );

        assertEquals(
            "Valor do seguro (0 a 20, 0 para recusar): ",
            console.saida()
        );
    }

    @Test
    public void mut31_perguntaSimNaoAceitaEspacosEExibeTexto() {
        ConsoleDeTeste console =
            new ConsoleDeTeste("  sIm  \n");

        assertTrue(
            console.entrada()
                .lerSimOuNao("Continuar? ")
        );

        assertEquals(
            "Continuar? ",
            console.saida()
        );
    }


    @Test
    public void mut44_comandoInvalidoNaoPodeRetornarNull() {
        ConsoleDeTeste console =
                new ConsoleDeTeste("INVALIDO\nH\n");

        Set<Acao> acoesPermitidas =
                new java.util.HashSet<>(
                    Arrays.asList(null, Acao.PEDIR_CARTA)
                );

        Acao resultado =
                console.entrada().lerAcao(acoesPermitidas);

        assertEquals(Acao.PEDIR_CARTA, resultado);

        assertEquals(
            "Escolha uma acao: "
            + "Acao invalida. Escolha uma das acoes listadas."
            + NL
            + "Escolha uma acao: ",
            console.saida()
        );
    }

}
