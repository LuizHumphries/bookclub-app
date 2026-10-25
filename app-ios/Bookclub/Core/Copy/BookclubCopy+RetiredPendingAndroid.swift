import Foundation

extension BookclubCopy {
    // Retired iOS surfaces (notes, photo upload, media). Kept only so the shared copy catalog still
    // carries the keys the unported Android UI reads. Delete with the Android port (2.5C).

    var clubImageLabel: String { localized("Club image", "Imagem do clube") }
    var clubImageAdd: String { localized("Add image", "Adicionar imagem") }
    var clubImageChange: String { localized("Change image", "Trocar imagem") }
    var clubImageRemove: String { localized("Remove image", "Remover imagem") }
    var clubImageFailed: String { localized("That image could not be used. Try another one.", "Não foi possível usar essa imagem. Tente outra.") }
    var clubImageTooLarge: String { localized("That image is too large. Choose an image up to 3 MB.", "Essa imagem é grande demais. Escolha uma imagem de até 3 MB.") }
    var bookNotesTitle: String { localized("Notes and Reviews", "Anotações e resenhas") }
    var bookTabNotes: String { localized("Notes", "Anotações") }
    var bookNotesLoading: String { localized("Loading your notes…", "Carregando suas anotações…") }
    var bookNotesEmpty: String { localized("A line that stayed with you? Keep it here.", "Uma frase que ficou com você? Guarde aqui.") }
    var bookWriteNote: String { localized("Write note", "Escrever anotação") }
    var bookNotePlaceholder: String { localized("Write your note", "Escreva sua anotação") }
    var bookAddNote: String { localized("Add note", "Adicionar anotação") }
    var bookCreateNote: String { localized("Create your note", "Criar sua anotação") }
    var bookNewNoteTitle: String { localized("New note", "Nova anotação") }
    var bookNoteSave: String { localized("Save", "Salvar") }
    var bookNoteDiscardTitle: String { localized("Discard this note?", "Descartar esta anotação?") }
    var bookNoteDiscardBody: String { localized("Your draft will be lost.", "O rascunho será perdido.") }
    var bookNoteDiscard: String { localized("Discard", "Descartar") }
    func bookNoteSaved(_ audience: String) -> String {
        localized("Note added for \(audience)", "Anotação adicionada para \(audience)")
    }
    var bookNoteAudienceTitle: String { localized("Who can see this?", "Quem pode ver?") }
    var bookNoteAudienceAllClubs: String { localized("All clubs", "Todos os clubes") }
    var bookNoteAudiencePrivate: String { localized("Everything private", "Tudo privado") }
    var bookNoteAudiencePerClub: String { localized("Per club", "Por clube") }
    var bookNoteAudienceOneClub: String { localized("1 club", "1 clube") }
    func bookNoteAudienceCount(_ count: Int) -> String {
        localized("\(count) clubs", "\(count) clubes")
    }
    var bookNoteAudienceNoClubs: String { localized("No eligible clubs for this book yet.", "Ainda não há clubes elegíveis para este livro.") }
    var bookNoteAudienceSelectAll: String { localized("Select all", "Selecionar todos") }
    var bookNoteAudienceOnlyMe: String { localized("Only me", "Só eu") }
    var bookNoteAudienceMyClubs: String { localized("Pick clubs", "Escolher clubes") }
    var bookNoteAudienceAnonymousSuffix: String { localized(" · Public", " · Pública") }
    var bookNotesAllTitle: String { localized("All notes", "Todas as anotações") }
    func bookNotesSeeAll(_ count: Int) -> String {
        localized("All notes · \(count)", "Todas as anotações · \(count)")
    }
    var bookNoteAudienceDone: String { localized("Done", "Concluído") }
    var bookNoteAudienceLoading: String { localized("Loading clubs…", "Carregando clubes…") }
    var bookNoteAudienceChange: String { localized("Change note privacy", "Alterar privacidade da anotação") }
    func bookNoteAudienceAccessibility(_ audience: String) -> String {
        localized("Note privacy: \(audience)", "Privacidade da anotação: \(audience)")
    }
    var bookNotePrivacySaved: String { localized("Note privacy saved", "Privacidade da anotação salva") }
    var bookNotePrivacySaveFailed: String { localized("Couldn't save note privacy", "Não foi possível salvar a privacidade da anotação") }
    var bookDeleteNote: String { localized("Delete note", "Excluir anotação") }
    var bookDeleteNoteTitle: String { localized("Delete this note?", "Excluir esta anotação?") }
    var bookDeleteNoteBody: String { localized("This note will be permanently deleted.", "Esta anotação será excluída e não poderá ser recuperada.") }
    var bookNoteDeleted: String { localized("Note deleted", "Anotação excluída") }
    var bookNoteDeleteFailed: String { localized("We couldn't delete this note. Try again.", "Não foi possível excluir esta anotação. Tente de novo.") }
    var bookEditNoteTitle: String { localized("Edit note", "Editar anotação") }
    var bookNoteKindPicker: String { localized("Type", "Tipo") }
    var bookKindNote: String { localized("Note", "Anotação") }
    var shareWithCommunityLabel: String { localized("Show on the book page", "Mostrar na página do livro") }
    var shareWithCommunityHelp: String { localized("Readers see it anonymously, never your name.", "Leitores veem de forma anônima, nunca seu nome.") }
    var shareWithCommunityFailed: String { localized("We couldn't change sharing for this note.", "Não foi possível alterar o compartilhamento desta anotação.") }
    var photoLabel: String { localized("Photo", "Foto") }
    var photoAdd: String { localized("Choose photo", "Escolher foto") }
    var photoChange: String { localized("Change photo", "Trocar foto") }
    var photoRemove: String { localized("Remove photo", "Remover foto") }
    var photoRemoving: String { localized("Removing photo", "Removendo foto") }
    var photoFailed: String { localized("We couldn't save that photo. Pick another one.", "Não foi possível salvar essa foto. Escolha outra.") }
    var photoTooLarge: String { localized("That photo is too large. Choose a simpler image.", "Essa foto é grande demais. Escolha uma imagem mais simples.") }
    var apiErrorPageReactionMediaQuota: String { localized("You've reached the media storage limit. Remove an existing image or GIF reaction, or publish text instead.", "Você atingiu o limite de armazenamento de mídia. Remova uma reação existente com imagem ou GIF, ou publique texto.") }
    var reactionsAddImage: String { localized("Add image", "Adicionar imagem") }
    var reactionsAddGIF: String { localized("Add GIF", "Adicionar GIF") }
    var reactionsMediaAltText: String { localized("Describe this image", "Descreva esta imagem") }
    var reactionsMediaCaption: String { localized("Caption (optional)", "Legenda (opcional)") }
    var reactionsMediaTooLarge: String { localized("Choose a file smaller than 1 MB.", "Escolha um arquivo menor que 1 MB.") }
    var reactionsMediaLoadFailed: String { localized("That media couldn't be added. Try another file.", "Não foi possível adicionar essa mídia. Tente outro arquivo.") }
    var reactionsRemoveMedia: String { localized("Remove media", "Remover mídia") }
    var reactionsMediaLoading: String { localized("Loading media", "Carregando mídia") }
}
