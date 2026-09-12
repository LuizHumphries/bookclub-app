import React from 'react';
import {Composition} from 'remotion';
import {BookclubUpdate, PageArtwork, type BookclubUpdateProps, type PageArtworkProps} from './BookclubUpdate';
import {ModalPreview} from './Preview';
import {BookclubEmailHero} from './BookclubEmailHero';

const defaults: BookclubUpdateProps = {language: 'en-US'};

// Ten stills: five release beats in each authored language. 1280x1200 is the modal's artwork
// band at 2x with room to bleed, and every page renders on a transparent ground.
const pageDefaults: Record<string, PageArtworkProps> = {
  BookclubUpdatePage1En: {language: 'en-US', step: 0},
  BookclubUpdatePage2En: {language: 'en-US', step: 1},
  BookclubUpdatePage3En: {language: 'en-US', step: 2},
  BookclubUpdatePage4En: {language: 'en-US', step: 3},
  BookclubUpdatePage5En: {language: 'en-US', step: 4},
  BookclubUpdatePage1Pt: {language: 'pt-BR', step: 0},
  BookclubUpdatePage2Pt: {language: 'pt-BR', step: 1},
  BookclubUpdatePage3Pt: {language: 'pt-BR', step: 2},
  BookclubUpdatePage4Pt: {language: 'pt-BR', step: 3},
  BookclubUpdatePage5Pt: {language: 'pt-BR', step: 4},
};

export const RemotionRoot: React.FC = () => (
  <>
    <Composition
      id="BookclubUpdateEn"
      component={BookclubUpdate}
      durationInFrames={540}
      fps={30}
      width={1080}
      height={1920}
      defaultProps={defaults}
    />
    <Composition
      id="BookclubUpdatePt"
      component={BookclubUpdate}
      durationInFrames={540}
      fps={30}
      width={1080}
      height={1920}
      defaultProps={{language: 'pt-BR'}}
    />
    {Object.entries(pageDefaults).map(([id, defaultProps]) => (
      <Composition
        key={id}
        id={id}
        component={PageArtwork}
        durationInFrames={1}
        fps={30}
        width={1280}
        height={1200}
        defaultProps={defaultProps}
      />
    ))}
    <Composition id="ModalPreview" component={ModalPreview} durationInFrames={1} fps={30} width={1000} height={900} />
    <Composition id="BookclubEmailHero" component={BookclubEmailHero} durationInFrames={24} fps={12} width={720} height={480} />
  </>
);
