
package com.blackjack.mut;

import com.blackjack.domain.action.Acao;
import com.blackjack.domain.action.AvaliadorDeAcoes;
import com.blackjack.domain.bet.Aposta;
import com.blackjack.domain.bet.Banca;
import com.blackjack.domain.card.Carta;
import com.blackjack.domain.card.Valor;
import com.blackjack.domain.deck.Baralho;
import com.blackjack.domain.hand.Mao;
import com.blackjack.domain.player.Banqueiro;
import com.blackjack.domain.player.Jogador;
import com.blackjack.domain.player.JogadorHumano;
import com.blackjack.result.CalculadoraDePagamento;
import com.blackjack.result.ResolvedorDeResultado;
import com.blackjack.result.Resultado;
import com.blackjack.round.Rodada;
import com.blackjack.testsupport.BaralhoDeTeste;
import com.blackjack.testsupport.ProvedorDeDecisaoRoteirizado;
import com.blackjack.ui.VisaoDoJogo;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

/** Testes de mutacao: verificam eventos observaveis de uma rodada. */
public class MutacaoRodadaTest {

    private static final class VisaoAuditavel implements VisaoDoJogo {
        final List<String> eventos = new ArrayList<>();

        @Override
        public void exibirBoasVindas() {
            eventos.add("BOAS_VINDAS");
        }

        @Override
        public void exibirInicioDaRodada(int n) {
            eventos.add("INICIO:" + n);
        }

        @Override
        public void exibirMao(String nome, Mao mao, int indice, int total) {
            eventos.add("MAO:" + nome + ":" + indice + "/" + total
                    + ":" + mao.pontuacaoAtual().valor());
        }

        @Override
        public void exibirCartaVisivelDoBanqueiro(Carta carta) {
            eventos.add("VISIVEL:" + carta.valor());
        }

        @Override
        public void exibirMaoFinalDoBanqueiro(Banqueiro banqueiro) {
            eventos.add("BANQUEIRO_FINAL:"
                    + banqueiro.mao().pontuacaoAtual().valor());
        }

        @Override
        public void exibirAcoesDisponiveis(Set<Acao> acoes) {
            eventos.add("ACOES:" + acoes);
        }

        @Override
        public void exibirMensagem(String mensagem) {
            eventos.add("MENSAGEM:" + mensagem);
        }

        @Override
        public void exibirResultadoDaMao(
                String nome, int indice, int total,
                Resultado resultado, int aposta, int pagamento) {
            eventos.add("RESULTADO:" + nome + ":" + indice + "/" + total
                    + ":" + resultado + ":" + aposta + ":" + pagamento);
        }

        @Override
        public void exibirResultadoDoSeguro(
                String nome, Resultado resultado, int aposta, int pagamento) {
            eventos.add("SEGURO:" + nome + ":" + resultado
                    + ":" + aposta + ":" + pagamento);
        }

        @Override
        public void exibirBanca(String nome, int saldo) {
            eventos.add("BANCA:" + nome + ":" + saldo);
        }

        @Override
        public void exibirResumoDoJogo(
                int n, List<Jogador> jogadores, Map<Jogador, Integer> saldos) {
            eventos.add("RESUMO:" + n);
        }

        @Override
        public void exibirJogadorRemovido(String nome) {
            eventos.add("REMOVIDO:" + nome);
        }
    }

    private static final class Cenario {
        final Banca banca;
        final JogadorHumano jogador;
        final Banqueiro banqueiro = new Banqueiro();
        final VisaoAuditavel visao = new VisaoAuditavel();
        final Rodada rodada;

        Cenario(
                int bancaInicial, int aposta,
                Valor j1, Valor j2, Valor b1, Valor b2,
                Valor[] proximas, ProvedorDeDecisaoRoteirizado provedor) {

            banca = new Banca(bancaInicial);
            jogador = new JogadorHumano("Jogador", banca, provedor);

            Baralho baralho = BaralhoDeTeste.paraRodada(
                    Arrays.asList(j1, j2),
                    Arrays.asList(b1, b2),
                    Arrays.asList(proximas));

            rodada = new Rodada(
                    baralho,
                    Collections.<Jogador>singletonList(jogador),
                    banqueiro,
                    Collections.<Jogador, Aposta>singletonMap(
                            jogador, new Aposta(aposta)),
                    new AvaliadorDeAcoes(),
                    new ResolvedorDeResultado(),
                    new CalculadoraDePagamento(),
                    visao);
        }

        void executar() {
            rodada.jogar();
        }
    }

    private static void emOrdem(List<String> eventos, String... itens) {
        int posicao = -1;

        for (String item : itens) {
            int indice = eventos.subList(posicao + 1, eventos.size())
                    .indexOf(item);

            assertTrue(
                    "Evento nao encontrado em ordem: "
                    + item + " em " + eventos,
                    indice >= 0);

            posicao += indice + 1;
        }
    }

    @Test
    public void mut32_vitoriaTemDistribuicaoExibicaoELiquidacaoCorretas() {
        Cenario c = new Cenario(
                100, 40, Valor.DEZ, Valor.OITO, Valor.DEZ, Valor.SETE,
                new Valor[]{},
                new ProvedorDeDecisaoRoteirizado(Acao.PARAR));

        c.executar();

        assertEquals(140, c.banca.saldo());

        emOrdem(c.visao.eventos,
                "VISIVEL:DEZ",
                "MAO:Jogador:1/1:18",
                "MAO:Jogador:1/1:18",
                "BANQUEIRO_FINAL:17",
                "RESULTADO:Jogador:1/1:VITORIA:40:80",
                "BANCA:Jogador:140");
    }

    @Test
    public void mut33_estouroExibeMaoFinalEMensagemAntesDeLiquidar() {
        Cenario c = new Cenario(
                100, 40, Valor.DEZ, Valor.SETE, Valor.DEZ, Valor.OITO,
                new Valor[]{Valor.SEIS},
                new ProvedorDeDecisaoRoteirizado(Acao.PEDIR_CARTA));

        c.executar();

        assertEquals(60, c.banca.saldo());

        emOrdem(c.visao.eventos,
                "MAO:Jogador:1/1:17",
                "MAO:Jogador:1/1:23",
                "MENSAGEM:Jogador estourou!",
                "BANQUEIRO_FINAL:18",
                "RESULTADO:Jogador:1/1:DERROTA:40:0",
                "BANCA:Jogador:60");
    }

    @Test
    public void mut34_blackjackNaturalEhAnunciadoEPagoNoIndiceCorreto() {
        Cenario c = new Cenario(
                100, 40, Valor.AS, Valor.REI, Valor.DEZ, Valor.SETE,
                new Valor[]{},
                new ProvedorDeDecisaoRoteirizado());

        c.executar();

        assertEquals(160, c.banca.saldo());

        emOrdem(c.visao.eventos,
                "MAO:Jogador:1/1:21",
                "MENSAGEM:Jogador tem Blackjack natural!",
                "BANQUEIRO_FINAL:17",
                "RESULTADO:Jogador:1/1:VITORIA_BLACKJACK_NATURAL:40:100",
                "BANCA:Jogador:160");
    }

    @Test
    public void mut35_seguroRecusadoPeloBanqueiroGeraMensagensEPagamentos() {
        ProvedorDeDecisaoRoteirizado decisao =
                new ProvedorDeDecisaoRoteirizado(Acao.PARAR)
                        .comSeguro(20);

        Cenario c = new Cenario(
                100, 40, Valor.DEZ, Valor.NOVE, Valor.AS, Valor.SETE,
                new Valor[]{},
                decisao);

        c.executar();

        assertEquals(120, c.banca.saldo());

        emOrdem(c.visao.eventos,
                "MENSAGEM:Jogador: a carta visivel do banqueiro e um As. Voce pode apostar um seguro de ate 20.",
                "MENSAGEM:O banqueiro verificou a carta oculta: NAO tem Blackjack natural.",
                "SEGURO:Jogador:SEGURO_PERDIDO:20:0",
                "RESULTADO:Jogador:1/1:VITORIA:40:80",
                "BANCA:Jogador:120");
    }

    @Test
    public void mut36_blackjackDoBanqueiroSuspendeAcoesEPagaSeguro() {
        Cenario c = new Cenario(
                100, 40, Valor.DEZ, Valor.SETE, Valor.AS, Valor.REI,
                new Valor[]{},
                new ProvedorDeDecisaoRoteirizado().comSeguro(20));

        c.executar();

        assertEquals(100, c.banca.saldo());

        emOrdem(c.visao.eventos,
                "MENSAGEM:O banqueiro verificou a carta oculta: TEM Blackjack natural! A rodada termina sem novas jogadas.",
                "BANQUEIRO_FINAL:21",
                "SEGURO:Jogador:SEGURO_PAGO:20:60",
                "RESULTADO:Jogador:1/1:DERROTA:40:0",
                "BANCA:Jogador:100");
    }

    @Test
    public void mut37_splitGeraDoisResultadosComIndicesCorretos() {
        Cenario c = new Cenario(
                100, 20, Valor.OITO, Valor.OITO, Valor.DEZ, Valor.SETE,
                new Valor[]{Valor.DEZ, Valor.TRES},
                new ProvedorDeDecisaoRoteirizado(
                        Acao.DIVIDIR, Acao.PARAR, Acao.PARAR));

        c.executar();

        assertEquals(100, c.banca.saldo());

        emOrdem(c.visao.eventos,
                "MAO:Jogador:1/1:16",
                "MAO:Jogador:1/1:16",
                "MAO:Jogador:1/2:18",
                "MAO:Jogador:2/2:11",
                "BANQUEIRO_FINAL:17",
                "RESULTADO:Jogador:1/2:VITORIA:20:40",
                "RESULTADO:Jogador:2/2:DERROTA:20:0",
                "BANCA:Jogador:100");
    }

    @Test
    public void mut38_doubleRegistraApostaDobradaEPontuacaoFinal() {
        Cenario c = new Cenario(
                100, 40, Valor.DEZ, Valor.SEIS, Valor.DEZ, Valor.SETE,
                new Valor[]{Valor.QUATRO},
                new ProvedorDeDecisaoRoteirizado(Acao.DOBRAR));

        c.executar();

        assertEquals(180, c.banca.saldo());

        emOrdem(c.visao.eventos,
                "MAO:Jogador:1/1:16",
                "MAO:Jogador:1/1:20",
                "BANQUEIRO_FINAL:17",
                "RESULTADO:Jogador:1/1:VITORIA:80:160",
                "BANCA:Jogador:180");
    }


    @Test
    public void mut39_pararNaoMostraMaoExtra() {
        Cenario c = new Cenario(
                100, 40,
                Valor.DEZ, Valor.OITO,
                Valor.DEZ, Valor.SETE,
                new Valor[]{},
                new ProvedorDeDecisaoRoteirizado(Acao.PARAR));

        c.executar();

        assertEquals(2, Collections.frequency(
                c.visao.eventos,
                "MAO:Jogador:1/1:18"));
    }

    @Test
    public void mut40_doubleSemEstouroNaoAnunciaEstouro() {
        Cenario c = new Cenario(
                100, 40,
                Valor.DEZ, Valor.SEIS,
                Valor.DEZ, Valor.SETE,
                new Valor[]{Valor.QUATRO},
                new ProvedorDeDecisaoRoteirizado(Acao.DOBRAR));

        c.executar();

        assertFalse(c.visao.eventos.contains(
                "MENSAGEM:Jogador estourou!"));

        assertEquals(1, Collections.frequency(
                c.visao.eventos,
                "MAO:Jogador:1/1:20"));
    }

    @Test
    public void mut41_hitSemEncerrarNaoMostraMaoDuasVezes() {
        Cenario c = new Cenario(
                100, 40,
                Valor.NOVE, Valor.QUATRO,
                Valor.DEZ, Valor.OITO,
                new Valor[]{Valor.DOIS},
                new ProvedorDeDecisaoRoteirizado(
                        Acao.PEDIR_CARTA, Acao.PARAR));

        c.executar();

        assertEquals(1, Collections.frequency(
                c.visao.eventos,
                "MAO:Jogador:1/1:15"));
    }

    @Test
    public void mut42_segundaMaoDivididaMantemIndiceNoEncerramento() {
        Cenario c = new Cenario(
                100, 20,
                Valor.OITO, Valor.OITO,
                Valor.DEZ, Valor.SETE,
                new Valor[]{
                        Valor.DEZ,
                        Valor.TRES,
                        Valor.REI
                },
                new ProvedorDeDecisaoRoteirizado(
                        Acao.DIVIDIR,
                        Acao.PARAR,
                        Acao.PEDIR_CARTA));

        c.executar();

        assertEquals(1, Collections.frequency(
                c.visao.eventos,
                "MAO:Jogador:2/2:21"));
    }

    @Test
    public void mut43_contextoVisivelChegaCorretamenteAoJogador() {
        final boolean[] chamado = {false};

        com.blackjack.domain.player.ProvedorDeDecisao provedor =
            new com.blackjack.domain.player.ProvedorDeDecisao() {

                @Override
                public Acao escolherAcao(
                        Mao mao,
                        Set<Acao> disponiveis,
                        com.blackjack.domain.action.ContextoDoJogo contexto) {

                    assertTrue(
                        contexto.cartaVisivelDoBanqueiro() != null
                    );

                    assertEquals(
                        Valor.DEZ,
                        contexto.cartaVisivelDoBanqueiro().valor()
                    );

                    chamado[0] = true;
                    return Acao.PARAR;
                }

                @Override
                public int escolherValorDoSeguro(int maximo) {
                    return 0;
                }
            };

        JogadorHumano jogador = new JogadorHumano(
                "Jogador",
                new Banca(100),
                provedor
        );

        Rodada rodada = new Rodada(
            BaralhoDeTeste.paraRodada(
                Arrays.asList(Valor.OITO, Valor.SETE),
                Arrays.asList(Valor.DEZ, Valor.OITO),
                Collections.<Valor>emptyList()
            ),
            Collections.<Jogador>singletonList(jogador),
            new Banqueiro(),
            Collections.<Jogador, Aposta>singletonMap(
                jogador, new Aposta(20)
            ),
            new AvaliadorDeAcoes(),
            new ResolvedorDeResultado(),
            new CalculadoraDePagamento(),
            new VisaoAuditavel()
        );

        rodada.jogar();

        assertTrue(chamado[0]);
    }

}
