package com.portifolio.service;

import com.portifolio.dto.CandidaturaRequest;
import com.portifolio.dto.CandidaturaResponse;
import com.portifolio.exception.ConflictException;
import com.portifolio.exception.ResourceNotFoundException;
import com.portifolio.model.Candidatura;
import com.portifolio.model.PerfilArtista;
import com.portifolio.model.Usuario;
import com.portifolio.model.Vaga;
import com.portifolio.model.enums.StatusCandidatura;
import com.portifolio.model.enums.TipoUsuario;
import com.portifolio.repository.CandidaturaRepository;
import com.portifolio.repository.PerfilArtistaRepository;
import com.portifolio.repository.VagaRepository;
import com.portifolio.security.AuthenticatedUserResolver;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CandidaturaService {

    private final CandidaturaRepository candidaturaRepository;
    private final VagaRepository vagaRepository;
    private final PerfilArtistaRepository perfilArtistaRepository;
    private final AuthenticatedUserResolver authenticatedUserResolver;

    @Transactional(readOnly = true)
    public List<CandidaturaResponse> listarTodos() {
        Usuario usuario = usuarioAtualObrigatorio();
        List<Candidatura> candidaturas;

        if (usuario.getTipoUsuario() == TipoUsuario.ARTISTA) {
            candidaturas = candidaturaRepository.findByArtistaUsuarioId(usuario.getId());
        } else if (usuario.getTipoUsuario() == TipoUsuario.CONTRATANTE) {
            candidaturas = candidaturaRepository.findByVaga_Contratante_UsuarioId(usuario.getId());
        } else {
            throw new AccessDeniedException("Tipo de usuário sem acesso a candidaturas.");
        }

        return candidaturas.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CandidaturaResponse buscarPorId(Long id) {
        Usuario usuario = usuarioAtualObrigatorio();
        Candidatura candidatura = candidaturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidatura não encontrada."));
        exigirLeituraPermitida(candidatura, usuario);
        return toResponse(candidatura);
    }

    @Transactional
    public CandidaturaResponse criar(CandidaturaRequest request) {
        Usuario usuario = usuarioAtualObrigatorio();
        if (usuario.getTipoUsuario() != TipoUsuario.ARTISTA
                || !Objects.equals(usuario.getId(), request.getArtistaId())) {
            throw new AccessDeniedException("A candidatura só pode ser criada pelo próprio artista.");
        }
        if (request.getStatus() != null && request.getStatus() != StatusCandidatura.PENDENTE) {
            throw new AccessDeniedException("O artista não pode definir o status inicial da candidatura.");
        }
        if (candidaturaRepository.existsByVagaIdAndArtistaUsuarioId(request.getVagaId(), usuario.getId())) {
            throw new ConflictException("Já existe candidatura para esta vaga e artista.");
        }
        Vaga vaga = vagaRepository.findById(request.getVagaId())
                .orElseThrow(() -> new ResourceNotFoundException("Vaga não encontrada."));
        PerfilArtista artista = perfilArtistaRepository.findById(usuario.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Perfil de artista não encontrado."));
        Candidatura candidatura = new Candidatura();
        candidatura.setVaga(vaga);
        candidatura.setArtista(artista);
        preencherCandidatura(candidatura, request);
        candidatura.setStatus(StatusCandidatura.PENDENTE);
        candidatura.setDataCandidatura(LocalDateTime.now());
        return toResponse(candidaturaRepository.save(candidatura));
    }

    @Transactional
    public CandidaturaResponse atualizar(Long id, CandidaturaRequest request) {
        Usuario usuario = usuarioAtualObrigatorio();
        Candidatura candidatura = candidaturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidatura não encontrada."));
        exigirIdsImutaveis(candidatura, request);

        if (usuario.getTipoUsuario() == TipoUsuario.ARTISTA) {
            exigirProprioArtista(candidatura, usuario);
            if (request.getStatus() != null && request.getStatus() != candidatura.getStatus()) {
                throw new AccessDeniedException("O artista não pode alterar o status da candidatura.");
            }
            preencherCandidatura(candidatura, request);
        } else if (usuario.getTipoUsuario() == TipoUsuario.CONTRATANTE) {
            exigirContratanteDaVaga(candidatura, usuario);
            if (request.getStatus() != null) {
                candidatura.setStatus(request.getStatus());
            }
        } else {
            throw new AccessDeniedException("Tipo de usuário sem permissão para atualizar candidaturas.");
        }

        return toResponse(candidaturaRepository.save(candidatura));
    }

    @Transactional
    public void deletar(Long id) {
        Usuario usuario = usuarioAtualObrigatorio();
        Candidatura candidatura = candidaturaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidatura não encontrada."));
        exigirProprioArtista(candidatura, usuario);
        candidaturaRepository.delete(candidatura);
    }

    private Usuario usuarioAtualObrigatorio() {
        return authenticatedUserResolver.usuarioAtual()
                .orElseThrow(() -> new AccessDeniedException("Usuário autenticado não encontrado."));
    }

    private void exigirLeituraPermitida(Candidatura candidatura, Usuario usuario) {
        boolean artistaDaCandidatura = usuario.getTipoUsuario() == TipoUsuario.ARTISTA
                && pertenceAoArtista(candidatura, usuario);
        boolean contratanteDaVaga = usuario.getTipoUsuario() == TipoUsuario.CONTRATANTE
                && pertenceAoContratante(candidatura, usuario);
        if (!artistaDaCandidatura && !contratanteDaVaga) {
            throw new AccessDeniedException("Sem permissão para acessar esta candidatura.");
        }
    }

    private void exigirProprioArtista(Candidatura candidatura, Usuario usuario) {
        if (usuario.getTipoUsuario() != TipoUsuario.ARTISTA || !pertenceAoArtista(candidatura, usuario)) {
            throw new AccessDeniedException("Ação permitida apenas ao artista responsável pela candidatura.");
        }
    }

    private void exigirContratanteDaVaga(Candidatura candidatura, Usuario usuario) {
        if (usuario.getTipoUsuario() != TipoUsuario.CONTRATANTE || !pertenceAoContratante(candidatura, usuario)) {
            throw new AccessDeniedException("Ação permitida apenas ao contratante responsável pela vaga.");
        }
    }

    private boolean pertenceAoArtista(Candidatura candidatura, Usuario usuario) {
        return Objects.equals(candidatura.getArtista().getUsuarioId(), usuario.getId());
    }

    private boolean pertenceAoContratante(Candidatura candidatura, Usuario usuario) {
        return Objects.equals(candidatura.getVaga().getContratante().getUsuarioId(), usuario.getId());
    }

    private void exigirIdsImutaveis(Candidatura candidatura, CandidaturaRequest request) {
        if (!Objects.equals(candidatura.getVaga().getId(), request.getVagaId())
                || !Objects.equals(candidatura.getArtista().getUsuarioId(), request.getArtistaId())) {
            throw new AccessDeniedException("Não é permitido transferir uma candidatura para outra vaga ou artista.");
        }
    }

    private void preencherCandidatura(Candidatura candidatura, CandidaturaRequest request) {
        candidatura.setMensagemApresentacao(request.getMensagemApresentacao());
        candidatura.setLinkPortfolioCandidatura(request.getLinkPortfolioCandidatura());
    }

    private CandidaturaResponse toResponse(Candidatura candidatura) {
        return CandidaturaResponse.builder()
                .id(candidatura.getId())
                .vagaId(candidatura.getVaga().getId())
                .artistaId(candidatura.getArtista().getUsuarioId())
                .mensagemApresentacao(candidatura.getMensagemApresentacao())
                .linkPortfolioCandidatura(candidatura.getLinkPortfolioCandidatura())
                .status(candidatura.getStatus())
                .dataCandidatura(candidatura.getDataCandidatura())
                .build();
    }
}
